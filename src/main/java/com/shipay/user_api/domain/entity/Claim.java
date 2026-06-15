package com.shipay.user_api.domain.entity;

import jakarta.persistence.*;
import lombok.*;

import java.util.List;

@Entity
@Table(name = "claims")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Claim {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "decription", nullable = false)
    private String description;

    @Column(nullable = false)
    private Boolean active;

    @ManyToMany(mappedBy = "claims")
    private List<User> users;

}
