package com.library.exception;

/**
 * 新增藏書時 ISBN 已存在。
 */
public class DuplicateIsbnException extends LibraryException {

    public DuplicateIsbnException(String isbn) {
        super("ISBN 已存在：" + isbn);
    }
<<<<<<< HEAD
}
=======
}
>>>>>>> b22fe71a1b34c09db551377502bd0c1a3d9444fa
