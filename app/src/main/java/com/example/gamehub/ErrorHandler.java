package com.example.gamehub;

import com.google.firebase.FirebaseNetworkException;
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException;
import com.google.firebase.auth.FirebaseAuthInvalidUserException;
import com.google.firebase.auth.FirebaseAuthUserCollisionException;
import com.google.firebase.auth.FirebaseAuthWeakPasswordException;

public class ErrorHandler {

    public static String getFriendlyMessage(Exception e) {
        if (e == null) return "Unexpected error occurred.";

        if (e instanceof FirebaseAuthInvalidUserException) {
            return "Account not found.";
        } else if (e instanceof FirebaseAuthInvalidCredentialsException) {
            return "Incorrect password.";
        } else if (e instanceof FirebaseAuthUserCollisionException) {
            return "That email is already registered.";
        } else if (e instanceof FirebaseAuthWeakPasswordException) {
            return "Password is too weak.";
        } else if (e instanceof FirebaseNetworkException) {
            return "Check your internet connection.";
        }

        // Default or generic Firebase message
        String message = e.getMessage();
        if (message != null) {
            if (message.contains("badly formatted")) {
                return "Invalid email address.";
            }
            if (message.contains("user-not-found")) {
                return "Account not found.";
            }
        }

        return "Oops! Let's try that again.";
    }
}
