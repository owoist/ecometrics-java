const obj = (properties) => ({ type: "object", properties });
const num = { type: "number" };
const json = (schema) => ({ content: { "application/json": { schema } } });
const inputs = obj({
  kwh: num,
  gridFactor: num,
  diet: { type: "string", enum: ["vegan", "vegetarian", "pescatarian", "mixed", "meat_heavy"] },
  km: obj({ car: num, bike: num, bus: num, rail: num, flight: num }),
  lpgKg: num,
  wasteKg: num,
});
const ok = { 200: { description: "OK" } };

export default {
  openapi: "3.0.3",
  info: {
    title: "Ecometrics API",
    version: "1.0.0",
    description: "Carbon footprint calculation & tracking (Open / No Authentication).",
  },
  paths: {
    "/api/benchmarks": { get: { summary: "Benchmarks with source/year/units", responses: ok } },
    "/api/stats": {
      get: {
        summary: "Anonymous community statistics (aggregates only, withheld below 5 contributors)",
        responses: ok,
      },
    },
    "/api/calculate": {
      post: {
        summary: "Calculate footprint (stateless)",
        requestBody: json(inputs),
        responses: ok,
      },
    },
    "/api/footprints": {
      get: {
        summary: "List saved footprints",
        parameters: [{ name: "userId", in: "query", required: false, schema: { type: "string" } }],
        responses: ok,
      },
      post: {
        summary: "Calculate and save/overwrite a month",
        requestBody: json({
          allOf: [
            inputs,
            obj({
              month: { type: "string", example: "2026-10" },
              userId: { type: "string", example: "default-user" },
            }),
          ],
        }),
        responses: ok,
      },
    },
    "/api/footprints/{id}": {
      delete: {
        summary: "Delete a saved footprint",
        parameters: [{ name: "id", in: "path", required: true, schema: { type: "string" } }],
        responses: ok,
      },
    },
  },
};