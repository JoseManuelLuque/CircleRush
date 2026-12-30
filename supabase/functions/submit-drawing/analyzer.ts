// TypeScript port of app/src/main/java/com/jluqgon214/circlerush/domain/scoring/CircleAnalyzer.kt
// Keep this in sync with the Kotlin implementation. Golden vectors live in
// analyzer_test.ts and are also checked from the Android unit tests.

export type AnalysisError =
  | "INVALID_POINTS"
  | "TOO_FEW_POINTS"
  | "TOO_MANY_POINTS"
  | "TOO_SMALL"
  | "TOO_LARGE"
  | "NOT_A_CIRCLE"
  | "NOT_CLOSED"
  | "INCOMPLETE_CIRCLE"
  | "MULTIPLE_LOOPS"
  | "UNSTABLE_DRAWING";

export interface DrawingPoint {
  x: number;
  y: number;
}

export interface CircleAnalysisMetrics {
  centerX: number;
  centerY: number;
  radius: number;
  radialErrorRatio: number;
  closureErrorRatio: number;
  coverageTurns: number;
  roundness: number;
  smoothness: number;
  radialScore: number;
  closureScore: number;
  coverageScore: number;
  roundnessScore: number;
  smoothnessScore: number;
}

export interface CircleAnalysisResult {
  isValid: boolean;
  score: number;
  error: AnalysisError | null;
  metrics: CircleAnalysisMetrics | null;
}

export interface CircleAnalyzerConfig {
  minPoints: number;
  maxPoints: number;
  minDiameter: number;
  maxDiameter: number;
  radialTolerance: number;
  maxRadialErrorRatio: number;
  roundnessTolerance: number;
  minRoundness: number;
  closureTolerance: number;
  minCoverageTurns: number;
  fullCoverageTurns: number;
  maxLoops: number;
  minSmoothness: number;
}

export const DEFAULT_CONFIG: CircleAnalyzerConfig = {
  minPoints: 16,
  maxPoints: 10_000,
  minDiameter: 0.15,
  maxDiameter: 2.0,
  radialTolerance: 0.12,
  maxRadialErrorRatio: 0.15,
  roundnessTolerance: 0.97,
  minRoundness: 0.5,
  closureTolerance: 0.45,
  minCoverageTurns: 0.85,
  fullCoverageTurns: 0.92,
  maxLoops: 1.25,
  minSmoothness: 0.30,
};

const WEIGHT_RADIAL = 0.40;
const WEIGHT_CLOSURE = 0.20;
const WEIGHT_COVERAGE = 0.15;
const WEIGHT_SMOOTHNESS = 0.10;
const WEIGHT_ROUNDNESS = 0.15;
const SMOOTHNESS_TOLERANCE = 0.35;
const DUPLICATE_EPSILON_SQUARED = 1e-12;
const PI = Math.PI;

function clamp01(value: number): number {
  return Math.min(1, Math.max(0, value));
}

function invalid(
  error: AnalysisError,
  metrics: CircleAnalysisMetrics | null = null,
): CircleAnalysisResult {
  return { isValid: false, score: 0.0, error, metrics };
}

function wrapAngle(angle: number): number {
  let wrapped = angle;
  while (wrapped > PI) wrapped -= 2.0 * PI;
  while (wrapped < -PI) wrapped += 2.0 * PI;
  return wrapped;
}

function removeConsecutiveDuplicates(points: DrawingPoint[]): DrawingPoint[] {
  const result: DrawingPoint[] = [];
  for (const point of points) {
    const last = result.length > 0 ? result[result.length - 1] : null;
    if (last === null) {
      result.push(point);
    } else {
      const dx = point.x - last.x;
      const dy = point.y - last.y;
      if (dx * dx + dy * dy > DUPLICATE_EPSILON_SQUARED) {
        result.push(point);
      }
    }
  }
  return result;
}

interface CircleFit {
  centerX: number;
  centerY: number;
  radius: number;
}

function fitCircle(points: DrawingPoint[]): CircleFit | null {
  const count = points.length;
  if (count < 3) return null;

  let meanX = 0.0;
  let meanY = 0.0;
  for (const point of points) {
    meanX += point.x;
    meanY += point.y;
  }
  meanX /= count;
  meanY /= count;

  let suu = 0.0;
  let suv = 0.0;
  let svv = 0.0;
  let suuu = 0.0;
  let svvv = 0.0;
  let suvv = 0.0;
  let svuu = 0.0;

  for (const point of points) {
    const u = point.x - meanX;
    const v = point.y - meanY;
    const uu = u * u;
    const vv = v * v;
    suu += uu;
    suv += u * v;
    svv += vv;
    suuu += uu * u;
    svvv += vv * v;
    suvv += u * vv;
    svuu += v * uu;
  }

  const determinant = suu * svv - suv * suv;
  const scale = Math.max(1.0, suu * svv);
  if (!Number.isFinite(determinant) || Math.abs(determinant) <= 1e-12 * scale) {
    return null;
  }

  const rhsU = 0.5 * (suuu + suvv);
  const rhsV = 0.5 * (svvv + svuu);
  const centerU = (rhsU * svv - rhsV * suv) / determinant;
  const centerV = (suu * rhsV - suv * rhsU) / determinant;
  const radiusSquared = centerU * centerU + centerV * centerV +
    (suu + svv) / count;
  if (!Number.isFinite(radiusSquared) || radiusSquared <= 0.0) return null;

  return {
    centerX: meanX + centerU,
    centerY: meanY + centerV,
    radius: Math.sqrt(radiusSquared),
  };
}

function calculateSmoothness(
  points: DrawingPoint[],
  totalSweep: number,
): number {
  const orientation = totalSweep >= 0.0 ? 1.0 : -1.0;
  let previousDirection: number | null = null;
  let penaltySum = 0.0;
  let turnCount = 0;

  for (let index = 1; index < points.length; index++) {
    const previous = points[index - 1];
    const current = points[index];
    const dx = current.x - previous.x;
    const dy = current.y - previous.y;
    if (dx === 0.0 && dy === 0.0) continue;

    const direction = Math.atan2(dy, dx);
    if (previousDirection !== null) {
      const turn = wrapAngle(direction - previousDirection) * orientation;
      penaltySum += turn < 0.0 ? -turn : Math.max(0.0, turn - PI / 2.0);
      turnCount++;
    }
    previousDirection = direction;
  }

  if (turnCount === 0) return 0.0;
  const averagePenalty = penaltySum / turnCount;
  return clamp01(1.0 - averagePenalty / SMOOTHNESS_TOLERANCE);
}

export function analyzeDrawing(
  inputPoints: DrawingPoint[],
  config: CircleAnalyzerConfig = DEFAULT_CONFIG,
): CircleAnalysisResult {
  const points = inputPoints.map((p) => ({ x: Number(p.x), y: Number(p.y) }));

  if (points.some((p) => !Number.isFinite(p.x) || !Number.isFinite(p.y))) {
    return invalid("INVALID_POINTS");
  }
  if (points.length < config.minPoints) {
    return invalid("TOO_FEW_POINTS");
  }
  if (points.length > config.maxPoints) {
    return invalid("TOO_MANY_POINTS");
  }

  const cleaned = removeConsecutiveDuplicates(points);
  if (cleaned.length < config.minPoints) {
    return invalid("TOO_FEW_POINTS");
  }

  let minX = Infinity;
  let maxX = -Infinity;
  let minY = Infinity;
  let maxY = -Infinity;
  for (const point of cleaned) {
    if (point.x < minX) minX = point.x;
    if (point.x > maxX) maxX = point.x;
    if (point.y < minY) minY = point.y;
    if (point.y > maxY) maxY = point.y;
  }

  const width = maxX - minX;
  const height = maxY - minY;
  const diameter = Math.max(width, height);

  if (diameter < config.minDiameter) return invalid("TOO_SMALL");
  if (diameter > config.maxDiameter) return invalid("TOO_LARGE");

  const fit = fitCircle(cleaned);
  if (fit === null) return invalid("NOT_A_CIRCLE");
  if (!Number.isFinite(fit.radius) || fit.radius <= 0.0) {
    return invalid("NOT_A_CIRCLE");
  }

  const count = cleaned.length;
  let radialErrorSum = 0.0;
  let segmentLengthSum = 0.0;
  let minRadius = Infinity;
  let maxRadius = 0.0;
  const angles = new Array<number>(count);

  for (let index = 0; index < count; index++) {
    const point = cleaned[index];
    const dx = point.x - fit.centerX;
    const dy = point.y - fit.centerY;
    const distance = Math.hypot(dx, dy);
    radialErrorSum += Math.abs(distance - fit.radius);
    if (distance < minRadius) minRadius = distance;
    if (distance > maxRadius) maxRadius = distance;
    angles[index] = Math.atan2(dy, dx);

    if (index > 0) {
      const previous = cleaned[index - 1];
      segmentLengthSum += Math.hypot(
        point.x - previous.x,
        point.y - previous.y,
      );
    }
  }

  const averageSegmentLength = segmentLengthSum / (count - 1);
  const radialErrorRatio = radialErrorSum / count / fit.radius;
  const radialScore = clamp01(
    1.0 - radialErrorRatio / config.radialTolerance,
  );

  let totalSweep = 0.0;
  for (let index = 1; index < count; index++) {
    totalSweep += wrapAngle(angles[index] - angles[index - 1]);
  }
  const coverageTurns = Math.abs(totalSweep) / (2.0 * PI);
  const coverageScore = clamp01(coverageTurns / config.fullCoverageTurns);

  const start = cleaned[0];
  const end = cleaned[cleaned.length - 1];
  const closingDistance = Math.hypot(end.x - start.x, end.y - start.y);
  const closureExcess = Math.max(
    0.0,
    closingDistance - averageSegmentLength,
  );
  const closureErrorRatio = closureExcess / fit.radius;
  const closureScore = clamp01(
    1.0 - closureErrorRatio / config.closureTolerance,
  );

  const roundness = maxRadius > 0.0 ? minRadius / maxRadius : 0.0;
  const roundnessScore = clamp01(
    (roundness - config.minRoundness) /
      (config.roundnessTolerance - config.minRoundness),
  );

  const smoothnessScore = calculateSmoothness(cleaned, totalSweep);

  const metrics: CircleAnalysisMetrics = {
    centerX: fit.centerX,
    centerY: fit.centerY,
    radius: fit.radius,
    radialErrorRatio,
    closureErrorRatio,
    coverageTurns,
    roundness,
    smoothness: smoothnessScore,
    radialScore,
    closureScore,
    coverageScore,
    roundnessScore,
    smoothnessScore,
  };

  if (
    radialErrorRatio > config.maxRadialErrorRatio ||
    roundness < config.minRoundness
  ) {
    return invalid("NOT_A_CIRCLE", metrics);
  }
  if (smoothnessScore < config.minSmoothness) {
    return invalid("UNSTABLE_DRAWING", metrics);
  }
  if (coverageTurns > config.maxLoops) {
    return invalid("MULTIPLE_LOOPS", metrics);
  }
  if (closureErrorRatio > config.closureTolerance) {
    return invalid("NOT_CLOSED", metrics);
  }
  if (coverageTurns < config.minCoverageTurns) {
    return invalid("INCOMPLETE_CIRCLE", metrics);
  }

  const rawScore = (
    radialScore * WEIGHT_RADIAL +
    closureScore * WEIGHT_CLOSURE +
    coverageScore * WEIGHT_COVERAGE +
    smoothnessScore * WEIGHT_SMOOTHNESS +
    roundnessScore * WEIGHT_ROUNDNESS
  ) * 100.0;

  const clamped = Math.min(100.0, Math.max(0.0, rawScore));
  const rounded = Math.round(clamped * 100.0) / 100.0;
  return { isValid: true, score: rounded, error: null, metrics };
}
