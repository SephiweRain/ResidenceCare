package com.residencecare.service;

import com.residencecare.dao.UserDao;
import com.residencecare.model.Option;
import com.residencecare.model.Request;
import com.residencecare.model.Roles;
import com.residencecare.model.User;

import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

public class UserService {
    private final UserDao dao = new UserDao();

    public User login(String email, String password) throws ServiceException, SQLException {
        if (email == null || email.isBlank() || password == null || password.isEmpty()) {
            throw new ServiceException("Enter your email and password.");
        }
        Optional<User> user = dao.authenticate(email.trim(), password);
        if (user.isEmpty()) {
            throw new ServiceException("Incorrect email or password.");
        }
        if (!user.get().active()) {
            throw new ServiceException("This account has been deactivated. Contact the system administrator.");
        }
        return user.get();
    }

    public List<User> listAll() throws SQLException {
        return dao.listAll();
    }

    /** Active staff who can handle the request's category (e.g. IT_SUPPORT for Wi-Fi). */
    public List<User> staffFor(Request request) throws SQLException {
        return dao.activeByRole(request.handlerRoleId());
    }

    public void create(User actor, String fullName, String email, String password, Option role, Option room)
            throws ServiceException, SQLException {
        requireSysAdmin(actor);
        if (fullName.isBlank()) {
            throw new ServiceException("Full name is required.");
        }
        if (!email.trim().matches("^[^@\\s]+@[^@\\s]+$")) {
            throw new ServiceException("Enter a valid email address.");
        }
        if (password.length() < 8) {
            throw new ServiceException("The password must be at least 8 characters.");
        }
        boolean isStudent = Roles.STUDENT.equals(role.label());
        if (isStudent && room.id() == 0) {
            throw new ServiceException("A student must be linked to a room.");
        }
        dao.create(fullName.trim(), email.trim(), password, role.id(), isStudent ? room.id() : null);
    }

    public void setActive(User actor, User target, boolean active) throws ServiceException, SQLException {
        requireSysAdmin(actor);
        if (!active && actor.id() == target.id()) {
            throw new ServiceException("You cannot deactivate your own account.");
        }
        dao.setActive(target.id(), active);
    }

    public void resetPassword(User actor, User target, String newPassword) throws ServiceException, SQLException {
        requireSysAdmin(actor);
        if (newPassword.length() < 8) {
            throw new ServiceException("The password must be at least 8 characters.");
        }
        dao.resetPassword(target.id(), newPassword);
    }

    private void requireSysAdmin(User actor) throws ServiceException {
        if (!Roles.SYSTEM_ADMIN.equals(actor.roleName())) {
            throw new ServiceException("Only a system administrator can do this.");
        }
    }
}
