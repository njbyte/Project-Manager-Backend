package com.taskmanager.dto;

public record UserDto(long id, String firstName, String lastName, String email, String locale) {
    
    /**
     * Returns the full name of the user.
     */
    public String fullName() {
        if (firstName == null && lastName == null) return "User";
        if (firstName == null) return lastName;
        if (lastName == null) return firstName;
        return firstName + " " + lastName;
    }
}
