# Native Java Array Implementation (`ARRAY_IMPLEMENTATION.md`)

## 1. Overview
**RideIQ (Vehicle Fuel Mileage Tracker)** uses **native Java arrays (`T[]`)** as its primary core domain data structure via `com.rideiq.datastructure.ArrayManager<T>`. Core business logic avoids `ArrayList`, `LinkedList`, and `HashMap`, relying on fixed-capacity backing arrays with explicit occupied-slot counters (`int size`) and dynamic resizing via `Arrays.copyOf()`.

## 2. Core Array Allocations
| Entity Model | Array Declaration | Default Initial Capacity | Primary Purpose |
|---|---|---|---|
| `Vehicle` | `Vehicle[] vehicles = new Vehicle[100]` | 100 | User-scoped vehicle garage, sorting, searching, and comparisons |
| `Refuel` | `Refuel[] refuels = new Refuel[1000]` | 1000 | Manual & IoT-assisted refuel logs, date/odometer sorting, interval accumulation |
| `Distance` | `Distance[] distances = new Distance[1000]` | 1000 | Odometer intervals and Hall-effect wheel rotation distance records |
| `Mileage` | `Mileage[] mileages = new Mileage[1000]` | 1000 | Calculated mileage intervals, min/max/avg, consistency, and trend analysis |
| `IoTReading` | `IoTReading[] sensorReadings = new IoTReading[1000]` | 1000 | ESP32 telemetry readings and safe simulation records |

## 3. User-Scoped Isolation & Concurrency Safety
To prevent cross-user data leakage and concurrent modification errors, RideIQ **never** stores all users' data in one global static mutable array. Instead, each authenticated request loads the user's records from MySQL via JDBC `PreparedStatement` into a fresh, user-scoped `ArrayManager<T>` instance, performs array operations, and persists changes back through JDBC.

## 4. Supported Operations in `ArrayManager<T>`
- **Insert (`insert`, `insertAt`)**: Appends at `elements[size++]` or shifts right from `index`. Automatically calls `Arrays.copyOf(elements, elements.length * 2)` when full.
- **Delete (`deleteAt`, `deleteFirstMatching`)**: Shifts elements left (`elements[i] = elements[i + 1]`), clears trailing slot to `null`, decrements `size`.
- **Update (`update`)**: Overwrites `elements[index]` after bounds validation.
- **Traversal (`traverse`)**: Iterates indices `0 .. size - 1`.
- **Linear Search (`linearSearch`)**: Scans `0 .. size - 1` on unsorted arrays.
- **Binary Search (`binarySearch`)**: Iterative midpoint search on sorted arrays.
- **Selection Sort (`selectionSort`)** & **Insertion Sort (`insertionSort`)**: In-place sorting on `0 .. size - 1`.
- **Aggregations (`min`, `max`, `sum`, `average`)**: Single-pass array traversal.
- **Duplicate Detection (`containsDuplicate`)**: Compares candidate against occupied elements.
