package com.foodbridge.listing;

import java.io.Serializable;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;

import lombok.AllArgsConstructor;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode
@Embeddable
public class ListingAllergenId implements Serializable {
    @Column(name = "listing_id", nullable = false)
    private Long listingId;

    @Column(nullable = false, length = 100)
    private String allergen;
}
