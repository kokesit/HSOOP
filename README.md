# HSOOP — Smart Infrastructure Management System (SDG 9)

Java Swing desktop application demonstrating Object-Oriented Programming (encapsulation, abstraction, inheritance, polymorphism, interfaces, custom exceptions, static members, and CSV file handling) for **SDG 9: Industry, Innovation, and Infrastructure**.

## Features
- **7 Infrastructure Asset Types**: `Road`, `Bridge`, `Factory`, `Streetlight`, `SolarPanel`, `WaterPipe`, `TrafficSignal` (all extending abstract `Infrastructure` and implementing `Maintainable`).
- **Auto-incrementing Asset IDs**: Uses `private static int nextId` and `getTotalAssets()` in `Infrastructure`.
- **Issue Reporting & Tracking**: `Issue` class and dedicated **Issues** tab in the GUI with priority (`Low`, `Medium`, `High`), status (`Reported`, `In Progress`, `Resolved`), and CSV save/load.
- **Interactive Dashboard & Table**: Live KPI cards, search, type filter, condition bars, and CSV persistence (`sample_assets.csv` included).

## Compile, Run & Test
```bash
javac -d out src/*.java
java -cp out ProjectTest
java -cp out Main
```
