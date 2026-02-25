package com.shlok.splitwise.models;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.util.List;
@Getter
@Setter
@Entity
public class Expense extends BaseModel{
    private String description;
    private int amount;

    @ManyToOne
    private User createdBy;

    @Enumerated(EnumType.ORDINAL)
    private ExpenseType expenseType;

    @ManyToOne
    private Group group;

    @OneToMany(mappedBy = "expense")
    private List<ExpenseUser> expenseUsers;
    // List<ExpenseUser> expenseUsers; -> list of users who HAS_PAID, or HAD_TO_PAY.
    // Map<User, Amount> paidBy;
    // Map<User, Amount> hadToPay;
    // the issue was we were not able to store these maps in the database.
    // so that's why we converted them into separate class, that can behave like a map.


}
