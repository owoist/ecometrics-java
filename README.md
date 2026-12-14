# Ecometrics

A full-stack personal carbon footprint calculator and tracker featuring a **Node.js + Express + MongoDB** REST API and a **JavaFX** desktop application styled with **AtlantaFX**.

## Features

- **Monthly CO₂e Calculator**: Estimates monthly emissions across electricity, transport (car, bike, bus, rail, flight), diet, LPG, and waste, complete with ranked reduction recommendations.
- **Persistent History**: Saves, updates, and deletes monthly footprint records in MongoDB without requiring external authentication.
- **Community Insights & Benchmarks**: Visualizes monthly community trends, footprint distribution histograms, diet share breakdowns, and comparisons against India, World, and USA per-capita benchmarks.
- **Modern Desktop UI**: Built with JavaFX 21 and AtlantaFX, including live switching between Primer Light, Primer Dark, Nord Light, and Nord Dark themes.
- **Interactive API Docs**: Built-in Scalar OpenAPI reference at `http://localhost:4000/docs`.

## Screenshots

### Calculator & Emissions Breakdown
![Calculator & Tracker](.github/assets/calculator.png)

### Saved Monthly History
![Saved History](.github/assets/history.png)

### Community Insights & Benchmarks
![Community Stats](.github/assets/community-stats.png)

## Tech Stack

| Layer | Technologies |
| :--- | :--- |
| **Desktop Client** | Java 21, JavaFX 21, AtlantaFX, Jackson, Maven, `java.net.http.HttpClient` |
| **Backend API** | Node.js (ESM), Express, Mongoose, Zod, Scalar OpenAPI |
| **Database** | MongoDB 7 |
| **Runner / Tooling** | `concurrently`, `wait-on` |

## Project Structure

```text
ecometrics-suite/
├── package.json                  # Root orchestration scripts
├── backend/
│   ├── .env                      # Port & MongoDB URI configuration
│   ├── package.json
│   ├── sample-data/
│   │   └── footprints.json       # Sample community dataset
│   ├── scripts/
│   │   └── seed.js               # Database seeder
│   └── src/
│       ├── calc.js               # Emission factors, calculator & benchmarks
│       ├── footprint.js          # Mongoose schema & model
│       ├── index.js              # Express server & REST routes
│       ├── openapi.js            # OpenAPI 3.0 specification
│       ├── stats.js              # Community aggregation & caching
│       └── validation.js         # Zod input validation middleware
└── desktop-app/
    ├── pom.xml                   # Maven & JavaFX configuration
    └── src/main/java/com/ecometrics/
        ├── App.java              # JavaFX UI, charts & theme switcher
        ├── ApiClient.java        # Async REST client
        └── Models.java           # Request/response Java records

```

## Prerequisites

* **Node.js** v20.6 or higher (required for native `--env-file` support)
* **Java Development Kit (JDK)** 21
* **Apache Maven** 3.9+
* **MongoDB** (local `mongod` instance or Docker)

## Getting Started

### 1. Configure Backend Environment

Create `backend/.env`:

```env
PORT=4000
MONGODB_URI=mongodb://127.0.0.1:27017/ecometrics

```

### 2. Install Dependencies & Seed Sample Data

```bash
npm run setup

```

This installs root and backend dependencies and populates MongoDB with sample users so the Community Stats charts display immediately.

### 4. Run Backend & Desktop App Together

```bash
npm run dev

```

This starts the Express server on `http://localhost:4000`, waits until `/api/benchmarks` is reachable, and launches the JavaFX desktop window. Closing the desktop window automatically stops the backend process.

## API Endpoints

| Method | Endpoint | Description |
| --- | --- | --- |
| `POST` | `/api/calculate` | Stateless carbon footprint calculation and recommendations |
| `GET` | `/api/footprints` | List saved footprints (`?userId=...` optional, defaults to `default-user`) |
| `POST` | `/api/footprints` | Calculate and save/overwrite a `YYYY-MM` footprint entry |
| `DELETE` | `/api/footprints/:id` | Delete a saved footprint by MongoDB ID |
| `GET` | `/api/stats` | Aggregated community statistics (withheld below 5 contributors) |
| `GET` | `/api/benchmarks` | Regional and global per-capita CO₂ benchmarks |
| `GET` | `/docs` | Interactive Scalar API documentation |

## Useful Scripts

| Command | Description |
| --- | --- |
| `npm run dev` | Start backend + JavaFX desktop app concurrently |
| `npm run setup` | Install npm dependencies and seed MongoDB |
| `npm run mongo:up` | Start or create the `ecometrics-mongo` Docker container |
| `npm --prefix backend run seed` | Reset and re-seed sample community footprints |
| `npm --prefix backend run seed:clear` | Remove sample community data from MongoDB |