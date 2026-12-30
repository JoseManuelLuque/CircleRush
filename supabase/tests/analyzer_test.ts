import assert from "node:assert/strict";
import { readFileSync } from "node:fs";
import { fileURLToPath } from "node:url";
import { dirname, join } from "node:path";
import { analyzeDrawing, type DrawingPoint } from "../functions/submit-drawing/analyzer.ts";

const here = dirname(fileURLToPath(import.meta.url));
const vectors = JSON.parse(
  readFileSync(join(here, "golden_vectors.json"), "utf8"),
) as Record<
  string,
  { valid: boolean; score: number; error: string | null; points: number[][] }
>;

let checked = 0;
for (const [name, expected] of Object.entries(vectors)) {
  const points: DrawingPoint[] = expected.points.map(([x, y]) => ({ x, y }));
  const result = analyzeDrawing(points);
  assert.equal(result.isValid, expected.valid, `${name}: isValid`);
  assert.equal(result.error, expected.error, `${name}: error`);
  assert.ok(
    Math.abs(result.score - expected.score) <= 0.011,
    `${name}: score ${result.score} vs ${expected.score}`,
  );
  checked++;
  console.log(`ok ${name}: score=${result.score} error=${result.error}`);
}

console.log(`All ${checked} scoring parity vectors passed.`);
