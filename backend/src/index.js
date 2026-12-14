import { calcInputSchema, validate } from "./validation.js";
import { apiReference } from "@scalar/express-api-reference";
import cors from "cors";
import express from "express";
import mongoose from "mongoose";

import { calculate, benchmarks } from "./calc.js";
import { Footprint } from "./footprint.js";
import spec from "./openapi.js";
import { communityStats } from "./stats.js";

const { PORT = 4000, MONGODB_URI = "mongodb://127.0.0.1:27017/ecometrics" } = process.env;
const DEFAULT_USER = "default-user";

const app = express();
app.use(cors(), express.json());
app.use("/docs", apiReference({ content: spec }));
app.get("/openapi.json", (_, res) => res.json(spec));

app.get("/api/benchmarks", (_, res) => res.json(benchmarks));
app.get("/api/stats", (_, res, next) => communityStats(Footprint).then((d) => res.json(d), next));
app.post("/api/calculate", validate(calcInputSchema), (req, res) => res.json(calculate(req.body)));

// List saved footprints (defaults to "default-user" if no ?userId= query param is passed)
app.get("/api/footprints", async (req, res, next) => {
  try {
    const userId = req.query.userId || DEFAULT_USER;
    res.json(await Footprint.find({ userId }).sort({ month: 1 }));
  } catch (err) {
    next(err);
  }
});

// Save or overwrite a month's footprint
app.post("/api/footprints", async (req, res, next) => {
  try {
    const month = /^\d{4}-(0[1-9]|1[0-2])$/.test(req.body.month)
      ? req.body.month
      : new Date().toISOString().slice(0, 7);
    const userId = req.body.userId || DEFAULT_USER;
    const { month: _m, userId: _u, ...inputs } = req.body;

    res.json(
      await Footprint.findOneAndUpdate(
        { userId, month },
        { userId, month, inputs, result: calculate(inputs) },
        { upsert: true, new: true },
      ),
    );
  } catch (err) {
    next(err);
  }
});

// Delete a saved footprint by ID
app.delete("/api/footprints/:id", async (req, res, next) => {
  try {
    const d = await Footprint.findByIdAndDelete(req.params.id);
    d ? res.json({ deleted: true }) : res.status(404).json({ error: "Not found" });
  } catch (err) {
    next(err);
  }
});

app.use((err, _req, res, _next) => res.status(500).json({ error: err.message }));

await mongoose.connect(MONGODB_URI, { serverSelectionTimeoutMS: 5000 }).catch((e) => {
  console.error(
    `\nCould not connect to MongoDB at ${MONGODB_URI}\n  ${e.message}\n\n` +
      "Is MongoDB running? Start it with:\n" +
      "  docker run -d --name ecometrics-mongo -p 27017:27017 mongo:7\n",
  );
  process.exit(1);
});

app.listen(PORT, () =>
  console.log(`API http://localhost:${PORT}  Docs http://localhost:${PORT}/docs`),
);