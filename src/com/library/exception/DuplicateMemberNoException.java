package com.library.exception;

/**
 * 新增會員時會員編號已存在。
 */
public class DuplicateMemberNoException extends LibraryException {

    public DuplicateMemberNoException(String memberNo) {
        super("會員編號已存在：" + memberNo);
    }
<<<<<<< HEAD
}
=======
}
>>>>>>> b22fe71a1b34c09db551377502bd0c1a3d9444fa
