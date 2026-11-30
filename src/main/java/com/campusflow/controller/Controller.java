package com.campusflow.controller;

import com.campusflow.entity.*;
import com.campusflow.repository.*;
import com.campusflow.web.Html;
import com.campusflow.web.Request;

import java.sql.SQLException;
import java.time.LocalDate;
import java.util.*;

public interface Controller {
    boolean allows(String role);

    /** The content of the page. */
    String view(Request r) throws SQLException;

    /** Handles a form (save, delete...). */
    void post(String action, Request r) throws SQLException;
}
