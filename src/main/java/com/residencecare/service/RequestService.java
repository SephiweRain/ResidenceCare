package com.residencecare.service;

import com.residencecare.dao.LookupDao;
import com.residencecare.dao.RequestDao;
import com.residencecare.dao.UserDao;
import com.residencecare.model.Category;
import com.residencecare.model.Request;
import com.residencecare.model.Roles;
import com.residencecare.model.User;

import java.sql.SQLException;
import java.util.List;

/** Business rules: who may do what, and which status changes are allowed. */
public class RequestService {
    public static final String SUBMITTED = "Submitted";
    public static final String PENDING = "Pending Assignment";
    public static final String IN_PROGRESS = "In Progress";
    public static final String RESOLVED = "Resolved";
    public static final String REJECTED = "Rejected";

    private final RequestDao requests = new RequestDao();
    private final LookupDao lookup = new LookupDao();
    private final UserDao users = new UserDao();

    // ---- reading (each role only sees what it should) ----

    public List<Request> forStudent(User student) throws SQLException {
        return requests.forStudent(student.id());
    }

    public List<Request> forStaff(User staff) throws SQLException {
        return requests.forStaff(staff.id());
    }

    public List<Request> allForAdmin(User admin) throws ServiceException, SQLException {
        if (!Roles.RESIDENCE_ADMIN.equals(admin.roleName())) {
            throw new ServiceException("Only a residence administrator can view all requests.");
        }
        return requests.all();
    }

    // ---- student: submit ----

    public String submit(User student, Category category, String title, String description)
            throws ServiceException, SQLException {
        if (!Roles.STUDENT.equals(student.roleName())) {
            throw new ServiceException("Only students can submit requests.");
        }
        if (category == null) {
            throw new ServiceException("Choose a category.");
        }
        title = title.trim();
        description = description.trim();
        if (title.isEmpty() || description.isEmpty()) {
            throw new ServiceException("Title and description are required.");
        }
        if (title.length() > 120) {
            throw new ServiceException("The title must be 120 characters or fewer.");
        }
        if (description.length() > 2000) {
            throw new ServiceException("The description must be 2000 characters or fewer.");
        }
        return requests.create(student.id(), category.id(), title, description,
                lookup.statusId(SUBMITTED), lookup.statusId(PENDING));
    }

    // ---- administrator: assign ----

    public void assign(User actor, int requestId, int staffId) throws ServiceException, SQLException {
        if (!Roles.RESIDENCE_ADMIN.equals(actor.roleName())) {
            throw new ServiceException("Only a residence administrator can assign requests.");
        }
        Request r = requests.findById(requestId);
        if (r == null) {
            throw new ServiceException("That request no longer exists.");
        }
        if (!PENDING.equals(r.statusName()) && !IN_PROGRESS.equals(r.statusName())) {
            throw new ServiceException("Only requests that are pending or in progress can be assigned.");
        }
        User staff = users.activeByRole(r.handlerRoleId()).stream()
                .filter(u -> u.id() == staffId).findFirst().orElse(null);
        if (staff == null) {
            throw new ServiceException("That staff member cannot handle this category.");
        }
        requests.assign(requestId, staff.id(), staff.fullName(), actor.id(), r.statusId());
    }

    // ---- status changes ----

    /**
     * Allowed changes:
     * - Residence admin:  Pending Assignment -> Rejected (a reason is required)
     * - Assigned staff:   Pending Assignment -> In Progress, In Progress -> Resolved
     */
    public void changeStatus(User actor, int requestId, String newStatus, String note)
            throws ServiceException, SQLException {
        Request r = requests.findById(requestId);
        if (r == null) {
            throw new ServiceException("That request no longer exists.");
        }
        String from = r.statusName();
        boolean allowed = switch (actor.roleName()) {
            case Roles.RESIDENCE_ADMIN -> PENDING.equals(from) && REJECTED.equals(newStatus);
            case Roles.MAINTENANCE, Roles.IT_SUPPORT ->
                    r.assignedTo() != null && r.assignedTo() == actor.id()
                            && ((PENDING.equals(from) && IN_PROGRESS.equals(newStatus))
                            || (IN_PROGRESS.equals(from) && RESOLVED.equals(newStatus)));
            default -> false;
        };
        if (!allowed) {
            throw new ServiceException("You can't change this request from \"" + from + "\" to \""
                    + newStatus + "\".");
        }
        note = note == null ? "" : note.trim();
        if (REJECTED.equals(newStatus) && note.isEmpty()) {
            throw new ServiceException("Enter a reason for rejecting the request.");
        }
        if (note.length() > 500) {
            throw new ServiceException("The note must be 500 characters or fewer.");
        }
        requests.changeStatus(requestId, lookup.statusId(newStatus), actor.id(), note);
    }
}
