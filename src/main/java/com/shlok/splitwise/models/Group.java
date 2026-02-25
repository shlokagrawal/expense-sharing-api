package com.shlok.splitwise.models;

import jakarta.persistence.Entity;
import jakarta.persistence.ManyToMany;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import lombok.Getter;
import lombok.Setter;

import java.util.List;

@Getter
@Setter
@Entity(name = "usergroup")
public class Group extends BaseModel{

    private String name;

    @ManyToMany
    private List<User> members;

    @OneToMany(mappedBy = "group") // mapped by {group} attribute in other class {Expense class}.
    private List<Expense> expenses;

    @ManyToOne
    private User createdBy; // or we can say ADMIN
}

/* NOTES
* meaning of mappedBy
* Inside the Group class we have expenses, so Group class is dependent on expenses.
* In the Expense class we have Group there also. private Group group;
* the mapping between Expense & Group is M:1 & so mapping between Group & Expense will be 1:M.
* so we are defining relations two times. and this relation is same
* so how does spring will know that we are talking about the same cardinality or the same relation.
* if we don't mention MappedBy spring will consider it has two different relations.
* so at both the places mapping is same, so at one place we have to suppress the mapping that we have used in some other class, don't try to create new relation here.
* to suppress the mapping we will use like this (mappedBy = "group") we have written group here because to tell spring the relation between Expense & Group is already een mapped by Expense class with group variable - private Group group;
* */