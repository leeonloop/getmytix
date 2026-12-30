package com.getmytix.catalog.entity;

import jakarta.persistence.*;

/** A physical place: cinema hall, convention centre, amphitheatre. */
@Entity
@Table(name = "venues")
public class Venue {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(nullable = false) private String name;
    @Column(nullable = false) private String city;
    private String address;

    protected Venue() { }
    public Venue(String name, String city, String address) {
        this.name = name; this.city = city; this.address = address;
    }
    public Long getId() { return id; }
    public String getName() { return name; }
    public String getCity() { return city; }
    public String getAddress() { return address; }
}
