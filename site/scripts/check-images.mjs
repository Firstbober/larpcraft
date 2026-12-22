import { access } from "node:fs/promises";
import { fileURLToPath } from "node:url";
import path from "node:path";

const requiredImages = [
  "hero.png",
  "sprint.png",
  "hunger.png",
  "creative.png",
  "blocks.png",
  "food.png",
  "biomes-ocean.png",
  "biomes-mushroom.png",
  "mobs-enderman.png",
  "mobs-cavespider.png",
  "structures-mineshaft.png",
  "toggles.png"
];

const imageDirectory = path.resolve(path.dirname(fileURLToPath(import.meta.url)), "../../docs/images");
const missing = [];

for (const image of requiredImages) {
  try {
    await access(path.join(imageDirectory, image));
  } catch {
    missing.push(`docs/images/${image}`);
  }
}

if (missing.length) {
  console.error(`Missing required screenshots (${missing.length}):`);
  for (const image of missing) console.error(`  ${image}`);
  process.exitCode = 1;
} else {
  console.log(`All ${requiredImages.length} required screenshots are present.`);
}
