package com.library.service;

import com.library.dao.BookDAO;
import com.library.dao.LoanDAO;
import com.library.dao.MemberDAO;
import com.library.exception.AlreadyRenewedException;
import com.library.exception.BookNotAvailableException;
import com.library.exception.BorrowLimitExceededException;
import com.library.exception.EntityNotFoundException;
import com.library.exception.OverdueBlockException;
import com.library.exception.RenewalNotAllowedException;
import com.library.model.Book;
import com.library.model.Loan;
import com.library.model.Member;
import com.library.model.MemberRankingRow;
import com.library.model.OverdueReportRow;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * 借閱業務邏輯（F3 借書、F4 還書）與報表（F6）。
 * <p>
 * 本層是業務規則的落腳處：三道借書檢查、到期日計算、
 * 逾期罰金結算全部集中在此。
 */
public class LoanService {

    private final BookDAO bookDao;
    private final MemberDAO memberDao;
    private final LoanDAO loanDao;

    public LoanService(BookDAO bookDao, MemberDAO memberDao, LoanDAO loanDao) {
        this.bookDao = bookDao;
        this.memberDao = memberDao;
        this.loanDao = loanDao;
    }

    /**
     * 借書（F3）。依序通過三道檢查後才寫入借閱紀錄並扣減份數。
     *
     * @throws BookNotAvailableException    已無可借份數
     * @throws BorrowLimitExceededException 達同時借書上限
     * @throws OverdueBlockException        有逾期未還書籍
     */
    public Loan borrow(long bookId, long memberId) {
        Book book = bookDao.findById(bookId)
                .orElseThrow(() -> new EntityNotFoundException("找不到書籍 id=" + bookId));
        Member member = memberDao.findById(memberId)
                .orElseThrow(() -> new EntityNotFoundException("找不到會員 id=" + memberId));

        // 檢查 1：可借份數（電子書不限份數）
        if (!book.hasAvailableCopy()) {
            throw new BookNotAvailableException(book);
        }
        // 檢查 2：同時借書上限
        if (loanDao.countActiveByMember(memberId) >= member.borrowLimit()) {
            throw new BorrowLimitExceededException(member);
        }
        // 檢查 3：逾期封鎖
        if (loanDao.hasOverdue(memberId)) {
            throw new OverdueBlockException(member);
        }

        // 到期日 = 今天 + 書的借期 + 會員延長天數
        LocalDate today = LocalDate.now();
        LocalDate due = today.plusDays(book.loanDays() + member.extraDays());

        // 先寫紀錄再扣份數；任一檢查失敗都不會走到這裡，不留半套狀態
        Loan loan = loanDao.insert(new Loan(bookId, memberId, today, due));
        if (book.getType().isCopyLimited()) {
            bookDao.decrementAvailable(bookId);
        }
        return loan;
    }

    /**
     * 還書（F4）。計算逾期天數與罰金，更新紀錄並回補份數。
     *
     * @param loanId 借閱紀錄 id
     * @throws EntityNotFoundException 找不到未歸還的借閱紀錄
     */
    public ReturnResult returnBook(long loanId) {
        Loan loan = loanDao.findActiveById(loanId)
                .orElseThrow(() -> new EntityNotFoundException(
                        "找不到未歸還的借閱紀錄 id=" + loanId));
        Book book = bookDao.findById(loan.getBookId())
                .orElseThrow(() -> new EntityNotFoundException(
                        "借閱對應的書籍不存在 id=" + loan.getBookId()));

        LocalDate today = LocalDate.now();
        long overdueDays = loan.overdueDays(today);

        // 罰金 = 逾期天數 × 類型費率（電子書費率為 0）
        BigDecimal fine = BigDecimal.valueOf(overdueDays * (long) book.finePerDay());

        loan.close(today, fine);
        loanDao.update(loan);

        // 電子書不占份數，不需回補
        if (book.getType().isCopyLimited()) {
            bookDao.incrementAvailable(book.getId());
        }
        return new ReturnResult(loan, overdueDays, fine);
    }

    /**
     * 續借書籍。
     * <p>校驗規則：
     * 1. 該會員身份具備續借資格（學生不可續借，教職員可續借 7 天）。
     * 2. 每筆借閱僅限續借一次。
     * 3. 借閱未逾期（已逾期不得續借）。
     * 4. 會員名下無其他逾期未還書籍。
     *
     * @param loanId 借閱單 id
     * @return 續借後的 Loan 物件
     */
    public Loan renew(long loanId) {
        Loan loan = loanDao.findActiveById(loanId)
                .orElseThrow(() -> new EntityNotFoundException("找不到未歸還的借閱紀錄 id=" + loanId));
        Member member = memberDao.findById(loan.getMemberId())
                .orElseThrow(() -> new EntityNotFoundException("找不到借閱對應的會員 id=" + loan.getMemberId()));

        // 檢查 1：會員身份是否具備續借資格（學生 0 天不可續借）
        if (!member.canRenew()) {
            throw new RenewalNotAllowedException(
                    String.format("%s（%s）身份不具備續借資格", member.getName(), member.getType().label()));
        }

        // 檢查 2：是否已續借過
        if (loan.hasRenewed()) {
            throw new AlreadyRenewedException(loanId);
        }

        // 檢查 3：到期前才可續借（已逾期不可續借）
        LocalDate today = LocalDate.now();
        if (loan.isOverdue(today)) {
            throw new RenewalNotAllowedException("該書籍已逾期，無法續借，請直接辦理歸還");
        }

        // 檢查 4：逾期封鎖檢查（若會員有名下其他逾期書籍則不可續借）
        if (loanDao.hasOverdue(member.getId())) {
            throw new OverdueBlockException(member);
        }

        // 執行續借並更新到期日與續借次數
        loan.renew(member.renewalDays());
        loanDao.update(loan);
        return loan;
    }

    /** 全部未歸還的借閱紀錄。 */
    public List<Loan> listActiveLoans() {
        return loanDao.findAllActive();
    }

    /** 逾期借閱清單（F6），按逾期天數排序。 */
    public List<OverdueReportRow> overdueReport() {
        return loanDao.overdueReport();
    }

    /** 會員借閱排行（F6），預設前 10 名。 */
    public List<MemberRankingRow> memberRanking() {
        return loanDao.memberRanking(10);
    }
}
