package com.rideiq.datastructure;

import java.util.Arrays;
import java.util.Comparator;
import java.util.function.BiPredicate;
import java.util.function.Consumer;
import java.util.function.IntFunction;
import java.util.function.Predicate;
import java.util.function.ToDoubleFunction;

/**
 * Reusable native-array data structure manager for RideIQ.
 * Uses only raw Java arrays and Arrays.copyOf() with explicit occupied-slot counters.
 * No ArrayList, LinkedList, or HashMap is used inside this class.
 */
public class ArrayManager<T> {

    private T[] elements;
    private int size;

    public ArrayManager(T[] backingArray) {
        if (backingArray == null || backingArray.length == 0) {
            throw new IllegalArgumentException("Backing array must be non-null and have positive capacity.");
        }
        this.elements = backingArray;
        this.size = 0;
    }

    public int size() {
        return size;
    }

    public int capacity() {
        return elements.length;
    }

    public int emptySlots() {
        return elements.length - size;
    }

    public double utilizationPercent() {
        return elements.length == 0 ? 0.0 : (size * 100.0) / elements.length;
    }

    public boolean isEmpty() {
        return size == 0;
    }

    public T get(int index) {
        if (index < 0 || index >= size) {
            throw new IndexOutOfBoundsException("Index " + index + " out of bounds for size " + size);
        }
        return elements[index];
    }

    public T[] rawArray() {
        return elements;
    }

    /**
     * Appends an element at the end of the occupied region, dynamically resizing via Arrays.copyOf() if full.
     */
    public int insert(T item) {
        ensureCapacity(size + 1);
        elements[size] = item;
        return size++;
    }

    /**
     * Inserts an element at a specific index, shifting subsequent elements right.
     */
    public void insertAt(int index, T item) {
        if (index < 0 || index > size) {
            throw new IndexOutOfBoundsException("Insert index " + index + " out of bounds for size " + size);
        }
        ensureCapacity(size + 1);
        for (int i = size; i > index; i--) {
            elements[i] = elements[i - 1];
        }
        elements[index] = item;
        size++;
    }

    /**
     * Updates the element at a valid occupied index.
     */
    public void update(int index, T item) {
        if (index < 0 || index >= size) {
            throw new IndexOutOfBoundsException("Update index " + index + " out of bounds for size " + size);
        }
        elements[index] = item;
    }

    /**
     * Deletes the element at index, shifting subsequent elements left and clearing the trailing slot.
     */
    public T deleteAt(int index) {
        if (index < 0 || index >= size) {
            throw new IndexOutOfBoundsException("Delete index " + index + " out of bounds for size " + size);
        }
        T removed = elements[index];
        for (int i = index; i < size - 1; i++) {
            elements[i] = elements[i + 1];
        }
        elements[size - 1] = null;
        size--;
        return removed;
    }

    public boolean deleteFirstMatching(Predicate<T> matcher) {
        int idx = linearSearch(matcher);
        if (idx >= 0) {
            deleteAt(idx);
            return true;
        }
        return false;
    }

    /**
     * Linear traversal across occupied slots.
     */
    public void traverse(Consumer<T> visitor) {
        for (int i = 0; i < size; i++) {
            visitor.accept(elements[i]);
        }
    }

    /**
     * O(n) linear search on unsorted or sorted occupied elements.
     */
    public int linearSearch(Predicate<T> matcher) {
        for (int i = 0; i < size; i++) {
            if (matcher.test(elements[i])) {
                return i;
            }
        }
        return -1;
    }

    /**
     * O(log n) iterative binary search; caller must ensure the array is sorted by the same comparator.
     */
    public int binarySearch(T key, Comparator<T> comparator) {
        int low = 0;
        int high = size - 1;
        while (low <= high) {
            int mid = low + ((high - low) >>> 1);
            int cmp = comparator.compare(elements[mid], key);
            if (cmp == 0) {
                return mid;
            }
            if (cmp < 0) {
                low = mid + 1;
            } else {
                high = mid - 1;
            }
        }
        return -1;
    }

    /**
     * O(n^2) in-place selection sort on occupied elements.
     */
    public void selectionSort(Comparator<T> comparator) {
        for (int i = 0; i < size - 1; i++) {
            int minIdx = i;
            for (int j = i + 1; j < size; j++) {
                if (comparator.compare(elements[j], elements[minIdx]) < 0) {
                    minIdx = j;
                }
            }
            if (minIdx != i) {
                T tmp = elements[i];
                elements[i] = elements[minIdx];
                elements[minIdx] = tmp;
            }
        }
    }

    /**
     * O(n^2) in-place insertion sort on occupied elements (stable).
     */
    public void insertionSort(Comparator<T> comparator) {
        for (int i = 1; i < size; i++) {
            T key = elements[i];
            int j = i - 1;
            while (j >= 0 && comparator.compare(elements[j], key) > 0) {
                elements[j + 1] = elements[j];
                j--;
            }
            elements[j + 1] = key;
        }
    }

    public T min(Comparator<T> comparator) {
        if (size == 0) return null;
        T best = elements[0];
        for (int i = 1; i < size; i++) {
            if (comparator.compare(elements[i], best) < 0) {
                best = elements[i];
            }
        }
        return best;
    }

    public T max(Comparator<T> comparator) {
        if (size == 0) return null;
        T best = elements[0];
        for (int i = 1; i < size; i++) {
            if (comparator.compare(elements[i], best) > 0) {
                best = elements[i];
            }
        }
        return best;
    }

    public double sum(ToDoubleFunction<T> extractor) {
        double total = 0.0;
        for (int i = 0; i < size; i++) {
            total += extractor.applyAsDouble(elements[i]);
        }
        return total;
    }

    public double average(ToDoubleFunction<T> extractor) {
        return size == 0 ? 0.0 : sum(extractor) / size;
    }

    public boolean containsDuplicate(T candidate, BiPredicate<T, T> equalityCheck) {
        for (int i = 0; i < size; i++) {
            if (equalityCheck.test(elements[i], candidate)) {
                return true;
            }
        }
        return false;
    }

    public void ensureCapacity(int minCapacity) {
        if (minCapacity > elements.length) {
            int newCapacity = Math.max(minCapacity, elements.length * 2);
            resize(newCapacity);
        }
    }

    public void resize(int newCapacity) {
        if (newCapacity < size) {
            throw new IllegalArgumentException("New capacity (" + newCapacity + ") cannot be less than occupied size (" + size + ").");
        }
        elements = Arrays.copyOf(elements, newCapacity);
    }

    public T[] toExactArray(IntFunction<T[]> factory) {
        T[] out = factory.apply(size);
        for (int i = 0; i < size; i++) {
            out[i] = elements[i];
        }
        return out;
    }
}
