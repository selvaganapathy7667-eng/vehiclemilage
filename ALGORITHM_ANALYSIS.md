# Algorithm & Complexity Analysis (`ALGORITHM_ANALYSIS.md`)

## 1. Array Operations Complexity (`ArrayManager<T>`)
Let `n` be the number of occupied elements (`size`) and `C` be the backing array capacity (`elements.length`).

| Operation | Best Case | Average Case | Worst Case | Space | Notes |
|---|---|---|---|---|---|
| `insert(item)` (append) | `O(1)` | `O(1)` amortized | `O(n)` | `O(C)` | `O(n)` only when `Arrays.copyOf` doubles capacity |
| `insertAt(index, item)` | `O(1)` | `O(n)` | `O(n)` | `O(1)` extra | Shifts `n - index` elements right |
| `deleteAt(index)` | `O(1)` | `O(n)` | `O(n)` | `O(1)` | Shifts `n - index - 1` elements left |
| `update(index, item)` | `O(1)` | `O(1)` | `O(1)` | `O(1)` | Direct array index write |
| `traverse()` | `O(n)` | `O(n)` | `O(n)` | `O(1)` | Visits `0 .. n - 1` |
| `linearSearch(matcher)` | `O(1)` | `O(n)` | `O(n)` | `O(1)` | Works on unsorted or sorted arrays |
| `binarySearch(key, cmp)` | `O(1)` | `O(log n)` | `O(log n)` | `O(1)` | Requires array sorted by `cmp` |
| `selectionSort(cmp)` | `O(n²)` | `O(n²)` | `O(n²)` | `O(1)` | In-place, minimal swaps (`<= n - 1`) |
| `insertionSort(cmp)` | `O(n)` | `O(n²)` | `O(n²)` | `O(1)` | Stable, fast on nearly-sorted chronological logs |
| `min` / `max` / `sum` / `average` | `O(n)` | `O(n)` | `O(n)` | `O(1)` | Single linear scan |

## 2. Full-Tank & Partial-Refill Mileage Algorithm
1. Load user's `Refuel[]` into `ArrayManager<Refuel>` and sort chronologically with `insertionSort` (`O(n²)` worst case, `O(n)` when already ordered by date/odometer).
2. Traverse `0 .. n - 1`:
   - First full-tank entry sets `baselineFullTank` (`BASELINE`).
   - Partial refills (`fullTank == false`) accumulate `accumulatedFuel` and `accumulatedCost` (`PARTIAL_ACCUMULATING`).
   - Closing full-tank entry computes `distance = endOdo - baselineOdo`, `mileage = distance / accumulatedFuel` (`MEASURED`), and resets accumulators.
3. Overall average mileage is `totalValidDistance / totalCorrespondingFuel` (`O(n)`), never a naive mean of interval mileages.

## 3. IoT Distance & Interval Mileage Formulas
- `Distance (km) = (Wheel Rotations × Wheel Circumference in metres) / 1000`
- `Mileage (km/L) = Distance (km) / Fuel Consumed (L)` (computed only when `Fuel Consumed > 0` to prevent division by zero).
