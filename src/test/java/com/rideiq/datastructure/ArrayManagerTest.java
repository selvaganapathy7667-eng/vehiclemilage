package com.rideiq.datastructure;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.util.Comparator;

import org.junit.jupiter.api.Test;

import com.rideiq.model.Distance;

class ArrayManagerTest {

    @Test
    void supportsInsertDeleteUpdateResizeSearchSortAndAggregates() {
        ArrayManager<Integer> arr = new ArrayManager<>(new Integer[3]);
        arr.insert(40);
        arr.insert(10);
        arr.insert(30);
        assertThat(arr.capacity()).isEqualTo(3);

        // Triggers dynamic resize via Arrays.copyOf()
        arr.insert(20);
        assertThat(arr.capacity()).isEqualTo(6);
        assertThat(arr.size()).isEqualTo(4);

        // Update & duplicate check
        arr.update(1, 15);
        assertThat(arr.containsDuplicate(15, Integer::equals)).isTrue();
        assertThat(arr.linearSearch(x -> x == 30)).isEqualTo(2);

        // Selection sort + Binary search
        arr.selectionSort(Comparator.naturalOrder());
        assertThat(arr.toExactArray(Integer[]::new)).containsExactly(15, 20, 30, 40);
        assertThat(arr.binarySearch(30, Comparator.naturalOrder())).isEqualTo(2);

        // Insertion sort after inserting 5 at index 4
        arr.insert(5);
        arr.insertionSort(Comparator.naturalOrder());
        assertThat(arr.toExactArray(Integer[]::new)).containsExactly(5, 15, 20, 30, 40);

        // Min / Max / Avg
        assertThat(arr.min(Comparator.naturalOrder())).isEqualTo(5);
        assertThat(arr.max(Comparator.naturalOrder())).isEqualTo(40);
        assertThat(arr.average(Integer::doubleValue)).isEqualTo(22.0);

        // Delete shifts left
        Integer removed = arr.deleteAt(1);
        assertThat(removed).isEqualTo(15);
        assertThat(arr.toExactArray(Integer[]::new)).containsExactly(5, 20, 30, 40);
    }

    @Test
    void computesDistanceFromWheelRotations() {
        BigDecimal distKm = Distance.computeFromWheelRotations(1000L, new BigDecimal("1.850"));
        assertThat(distKm).isEqualByComparingTo("1.8500");
    }
}
