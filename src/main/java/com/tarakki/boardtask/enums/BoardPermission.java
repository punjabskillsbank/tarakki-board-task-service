package com.tarakki.boardtask.enums;

public enum BoardPermission {
    CAN_CREATE_BOARD,
    CAN_READ_BOARD,
    CAN_LIST_BOARD,
    CAN_UPDATE_BOARD,
    CAN_DELETE_BOARD,
    CAN_LIST_BOARD_MEMBER,
    CAN_READ_BOARD_MEMBER,
    CAN_ADD_BOARD_MEMBER,
    CAN_UPDATE_BOARD_MEMBER,
    CAN_REMOVE_BOARD_MEMBER,
    CAN_ASSIGN_BOARD_ROLE,
    CAN_CREATE_GROUP,
    CAN_READ_GROUP,
    CAN_UPDATE_GROUP,
    CAN_DELETE_GROUP,
    CAN_CREATE_TASK,
    CAN_READ_TASK,
    CAN_UPDATE_TASK,
    CAN_DELETE_TASK,
    CAN_ASSIGN_TASK;

    public static final class Names {
        public static final String CAN_CREATE_BOARD = "CAN_CREATE_BOARD";
        public static final String CAN_READ_BOARD = "CAN_READ_BOARD";
        public static final String CAN_LIST_BOARD = "CAN_LIST_BOARD";
        public static final String CAN_UPDATE_BOARD = "CAN_UPDATE_BOARD";
        public static final String CAN_DELETE_BOARD = "CAN_DELETE_BOARD";
        public static final String CAN_LIST_BOARD_MEMBER = "CAN_LIST_BOARD_MEMBER";
        public static final String CAN_READ_BOARD_MEMBER = "CAN_READ_BOARD_MEMBER";
        public static final String CAN_ADD_BOARD_MEMBER = "CAN_ADD_BOARD_MEMBER";
        public static final String CAN_UPDATE_BOARD_MEMBER = "CAN_UPDATE_BOARD_MEMBER";
        public static final String CAN_REMOVE_BOARD_MEMBER = "CAN_REMOVE_BOARD_MEMBER";
        public static final String CAN_ASSIGN_BOARD_ROLE = "CAN_ASSIGN_BOARD_ROLE";
        public static final String CAN_CREATE_GROUP = "CAN_CREATE_GROUP";
        public static final String CAN_READ_GROUP = "CAN_READ_GROUP";
        public static final String CAN_UPDATE_GROUP = "CAN_UPDATE_GROUP";
        public static final String CAN_DELETE_GROUP = "CAN_DELETE_GROUP";
        public static final String CAN_CREATE_TASK = "CAN_CREATE_TASK";
        public static final String CAN_READ_TASK = "CAN_READ_TASK";
        public static final String CAN_UPDATE_TASK = "CAN_UPDATE_TASK";
        public static final String CAN_DELETE_TASK = "CAN_DELETE_TASK";
        public static final String CAN_ASSIGN_TASK = "CAN_ASSIGN_TASK";

        private Names() {
        }
    }
}
