package com.cafechain.approval.demo;

import com.cafechain.approval.domain.Cafe;
import com.cafechain.approval.domain.Department;
import com.cafechain.approval.domain.Organization;
import com.cafechain.approval.domain.Person;

/** A small cafe chain with two regions, three cafes and everyone needed in the workflow. */
public final class DemoData {

    public static final String MEDITERRANEAN = "Mediterranean";
    public static final String AEGEAN = "Aegean";

    private DemoData() {
    }

    public static Organization organization() {
        Cafe lara = new Cafe("lara", "Lara", MEDITERRANEAN);
        Cafe konyaalti = new Cafe("konyaalti", "Konyaalti", MEDITERRANEAN);
        Cafe alsancak = new Cafe("alsancak", "Alsancak", AEGEAN);

        return new Organization()
                .addCafe(lara)
                .addCafe(konyaalti)
                .addCafe(alsancak)
                .addPerson(Person.cafeManager("elif", "Elif Kaya", lara))
                .addPerson(Person.cafeManager("deniz", "Deniz Arslan", konyaalti))
                .addPerson(Person.cafeManager("mert", "Mert Aksoy", alsancak))
                .addPerson(Person.regionalManager("selin", "Selin Kara", MEDITERRANEAN))
                .addPerson(Person.regionalManager("kerem", "Kerem Bal", AEGEAN))
                .addPerson(Person.categoryManager("ece", "Ece Tan", Department.FOOD))
                .addPerson(Person.categoryManager("burak", "Burak Demir", Department.TABLEWARE))
                .addPerson(Person.categoryManager("can", "Can Polat", Department.MAINTENANCE))
                .addPerson(Person.categoryManager("nil", "Nil Akman", Department.HUMAN_RESOURCES))
                .addPerson(Person.categoryManager("ada", "Ada Yaman", Department.MARKETING))
                .addPerson(Person.director("okan", "Okan Aras"));
    }
}
