package com.flatmate.household.application;

public record CreateHouseholdCommand(String name, String description,
                                     String defaultCurrency, String timezone) {
}
