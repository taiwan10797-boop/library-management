package com.library.ui;

<<<<<<< HEAD
import com.library.dao.BookDAO;
import com.library.dao.LoanDAO;
import com.library.dao.MemberDAO;
import com.library.service.BookService;
import com.library.service.LoanService;
import com.library.service.MemberService;

public class AppMain {

    private final BookService bookService;
    private final MemberService memberService;
    private final LoanService loanService;

    public AppMain() {
        BookDAO bookDao = new BookDAO();
        MemberDAO memberDao = new MemberDAO();
        LoanDAO loanDao = new LoanDAO();

        this.bookService = new BookService(bookDao);
        this.memberService = new MemberService(memberDao);
        this.loanService = new LoanService(bookDao, memberDao, loanDao);
    }

    public static void main(String[] args) {
        new AppMain().run();
    }

    public void run() {
        System.out.println("════════ 圖書館借閱管理系統 ════════");
        while (true) {
            printMainMenu();
            switch (InputHandler.input("請選擇")) {
                case "1" -> new BookMenu(this.bookService).bookMenu();
                case "2" -> new MemberMenu(this.memberService).memberMenu();
                case "3" -> new LoanMenu(this.loanService).loanMenu();
                case "4" -> new ReportMenu(this.loanService).reportMenu();
                case "0" -> {
                    System.out.println("再見！");
                    return;
                }
                default -> System.out.println("✘ 無效選項，請重新輸入");
            }
        }
    }

    private void printMainMenu() {
        System.out.println("""

                ──────── 主選單 ────────
                 1. 藏書管理
                 2. 會員管理
                 3. 借閱管理
                 4. 報表
                 0. 離開""");
    }

=======
public class AppMain {
    
    public static void main(String[] args){
        System.out.println("Hello World!");
    }
>>>>>>> b22fe71a1b34c09db551377502bd0c1a3d9444fa
}
