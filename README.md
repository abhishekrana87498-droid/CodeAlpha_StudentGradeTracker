# 🎓 CodeAlpha Student Grade Tracker v2

### A Modern, Database-Driven Java Desktop Application

\<p align="center">   \<strong>Manage Students • Track Academic Performance • Analyze Grades\</strong> \</p>

\<p align="center">   \<img src="[https://img.shields.io/badge/Java-17-orange?style=for-the-badge&logo=openjdk](https://img.shields.io/badge/Java-17-orange?style=for-the-badge\&logo=openjdk)" alt="Java 17"/>   \<img src="[https://img.shields.io/badge/Java%20Swing-GUI-blue?style=for-the-badge](https://img.shields.io/badge/Java%20Swing-GUI-blue?style=for-the-badge)" alt="Java Swing"/>   \<img src="[https://img.shields.io/badge/SQLite-Database-003B57?style=for-the-badge&logo=sqlite](https://img.shields.io/badge/SQLite-Database-003B57?style=for-the-badge\&logo=sqlite)" alt="SQLite"/>   \<img src="[https://img.shields.io/badge/FlatLaf-Modern%20UI-purple?style=for-the-badge](https://img.shields.io/badge/FlatLaf-Modern%20UI-purple?style=for-the-badge)" alt="FlatLaf"/>   \<img src="[https://img.shields.io/badge/Platform-Windows-lightgrey?style=for-the-badge&logo=windows](https://img.shields.io/badge/Platform-Windows-lightgrey?style=for-the-badge\&logo=windows)" alt="Windows"/> \</p>

---

## 📌 Overview

**CodeAlpha Student Grade Tracker v2** is a redesigned and database-driven Java desktop application developed to simplify student record management and academic performance tracking.

This project is a major rebuild of the original Student Grade Tracker, focusing on improved software architecture, persistent SQLite storage, reusable service layers, data validation, audit functionality, and a modern desktop interface.

The application is designed using Java Swing with FlatLaf to provide a clean and modern user interface.

## ✨ Key Features

### 📚 Student Management

- Structured student record management.
- Student information organization.
- Dedicated student management interface.

### 📊 Academic Analytics

- Grade calculation and performance analysis.
- Dashboard-oriented data visualization.
- Academic statistics and reporting foundation.

### 🗄️ Database Management

- SQLite database integration.
- Persistent local data storage.
- Database automatically created on first application launch.
- Organized data models and repository layer.

### ⚙️ Application Architecture

- MVC-inspired application structure.
- Dedicated service and repository layers.
- Input validation and grade calculation services.
- Audit and undo functionality.
- Animated dashboard shell and command palette.

## 🛠️ Technology Stack

| Technology   | Purpose                   |
| ------------ | ------------------------- |
| Java 17      | Core programming language |
| Java Swing   | Desktop GUI               |
| FlatLaf      | Modern UI styling         |
| SQLite       | Database management       |
| SQLite JDBC  | Database connectivity     |
| SLF4J        | Logging framework         |
| JUnit 5      | Testing                   |
| Git & GitHub | Version control           |

## 🏗️ Project Architecture

The application follows a modular architecture that separates UI components, business logic, and database operations.

```text
CodeAlpha_StudentTracker/
│
├── src/
│   ├── main/
│   │   └── java/
│   │       └── com/codealpha/gradetracker/
│   │           ├── model/
│   │           ├── repository/
│   │           ├── service/
│   │           ├── database/
│   │           └── view/
│   │               ├── students/
│   │               ├── common/
│   │               └── dashboard/
│   │
│   └── test/
│       └── java/
│
├── docs/
├── lib/
├── data/
├── .gitignore
├── setup-lib.bat
├── check.bat
├── run.bat
└── README.md
```

*Note: Directory structure is illustrative; actual package names and folders may vary.*

## 🚀 Getting Started

### Prerequisites

Before running the application, make sure you have:

- Windows operating system.
- Java Development Kit (JDK 17 or newer).
- Command Prompt or VS Code.
- Git (optional, for cloning the repository).

### 1. Clone the Repository

```bash
git clone https://github.com/abhishekrana87498-droid/CodeAlpha_StudentGradeTracker.git
```

### 2. Navigate to Project Directory

```bash
cd CodeAlpha_StudentGradeTracker
```

### 3. Setup Dependencies

Run the following command:

```cmd
setup-lib.bat
```

This script prepares the required Java libraries.

### 4. Build and Run Checks

```cmd
check.bat
```

The project includes self-checks for verifying important application components.

### 5. Launch the Application

```cmd
run.bat
```

The application should launch its desktop interface when the required dependencies and checks are configured correctly.

## 🗃️ Database Information

The application uses **SQLite** for local database storage.

**Database location:**

```text
data/gradetracker.db
```

The database file is designed to be generated automatically during the first application launch.

SQLite provides:

- Local persistent storage.
- No separate database server requirement.
- Lightweight database management.
- JDBC-based connectivity.

> Database files and personal records are excluded from Git tracking.

## 📁 Project Documentation

Additional technical documentation is maintained in the `docs/` directory.

| File              | Description                             |
| ----------------- | --------------------------------------- |
| `PHASES.md`       | Development phases and progress         |
| `ARCHITECTURE.md` | Application architecture and design     |
| `SPEC.md`         | Project requirements and specifications |
| `adr/`            | Architecture Decision Records           |

## 🗺️ Development Roadmap

The project is being developed incrementally.

- [ ] Phase 1 – Architecture and project planning
- [ ] Phase 2 – Database layer, models and repositories
- [ ] Phase 3 – Grade calculation and service foundation
- [ ] Phase 4 – Application shell and dashboard foundation
- [ ] Phase 5 – Complete student, profile and grade management
- [ ] Phase 6 – Login, roles and student portal
- [ ] Phase 7 – Testing, packaging and final documentation

*Phase checkmarks represent the development status documented in the project README, not independent verification of production readiness.*

## 🔮 Future Enhancements

- Advanced student performance analytics.
- Exportable academic reports.
- Role-based authentication.
- Improved dashboard visualizations.
- Enhanced data management.
- Application packaging and distribution.

## 👨‍💻 Developer

**Abhishek Rana**

BCA – Artificial Intelligence & Data Science

GitHub: [@abhishekrana87498-droid](https://github.com/abhishekrana87498-droid)

Portfolio: [Visit My Portfolio](https://abhishek-rana.netlify.app/)

---

## 📄 License

This project currently does not specify an open-source license.

---

\<p align="center">
&#x20; \<strong>Built with Java, SQLite and a focus on clean software architecture.\</strong>
\</p>
