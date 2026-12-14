import mongoose from "mongoose";

// One saved month per user. Shared by the API server and the sample-data seed script.
export const Footprint = mongoose.model(
  "Footprint",
  new mongoose.Schema(
    { userId: { type: String, index: true }, month: String, inputs: Object, result: Object },
    { timestamps: true },
  ).index({ userId: 1, month: 1 }, { unique: true }),
);
