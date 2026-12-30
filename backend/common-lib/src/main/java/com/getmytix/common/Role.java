package com.getmytix.common;

/**
 * Roles carried inside the JWT. WHY an enum shared by every service: the string
 * "ADMIN" must mean exactly the same thing in user-service (which issues the
 * token) and catalog-service (which checks it) - a shared enum makes a typo a
 * compile error instead of a silent security hole.
 */
public enum Role {
    USER, ADMIN, ORGANIZER
}
