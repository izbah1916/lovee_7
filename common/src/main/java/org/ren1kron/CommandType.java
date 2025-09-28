package org.ren1kron;

public enum CommandType {
    // auth
    REGISTER,
    LOGIN,
    LOGOUT,

    // ТЗ-команды коллекции
    HELP,
    INFO,
    SHOW,
    ADD,
    UPDATE,
    REMOVE_BY_ID,
    CLEAR,
    SAVE,
    EXECUTE_SCRIPT,
    EXIT,
    HEAD,
    REMOVE_HEAD,
    ADD_IF_MAX,
    REMOVE_ALL_BY_POPULATION_DENSITY,
    FILTER_LESS_THAN_POPULATION_DENSITY,
    PRINT_FIELD_DESCENDING_GOVERNMENT
}
