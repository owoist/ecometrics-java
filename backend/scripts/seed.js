// Loads the committed sample footprints into MongoDB so the public /stats page has community data.
//
//   npm run seed         replace all sample data with sample-data/footprints.json
//   npm run seed:clear   remove sample data only
//
// Sample users all have ids starting with "sample-user-". Real users' footprints are never touched.
import { readFile } from "node:fs/promises";
import mongoose from "mongoose";

import { calculate } from "../src/calc.js";
import { Footprint } from "../src/footprint.js";

const SAMPLE_PREFIX = /^sample-user-/;
const clearOnly = process.argv.includes("--clear");
const { MONGODB_URI } = process.env;

if (!MONGODB_URI) {
  console.error("MONGODB_URI is not set. Create backend/.env from .env.example first.");
  process.exit(1);
}

await mongoose.connect(MONGODB_URI, { serverSelectionTimeoutMS: 5000 }).catch((e) => {
  console.error(`Could not connect to MongoDB at ${MONGODB_URI}: ${e.message}`);
  process.exit(1);
});

const { deletedCount } = await Footprint.deleteMany({ userId: SAMPLE_PREFIX });
console.log(`Removed ${deletedCount} existing sample footprints.`);

if (!clearOnly) {
  const rows = JSON.parse(
    await readFile(new URL("../sample-data/footprints.json", import.meta.url), "utf8"),
  );
  const bad = rows.find((r) => !SAMPLE_PREFIX.test(r.userId));
  if (bad) throw new Error(`Sample row has a non-sample userId: ${bad.userId}`);

  // Results are recalculated from the inputs, so they always match the current emission factors.
  await Footprint.insertMany(rows.map((r) => ({ ...r, result: calculate(r.inputs) })));
  const users = new Set(rows.map((r) => r.userId)).size;
  console.log(`Inserted ${rows.length} footprints for ${users} sample users.`);
}

await mongoose.disconnect();
