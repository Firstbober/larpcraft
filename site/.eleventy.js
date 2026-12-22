const fs = require("node:fs");
const path = require("node:path");

module.exports = function (eleventyConfig) {
  eleventyConfig.addPassthroughCopy({ "src/assets": "assets" });

  const imageDirectory = path.resolve(__dirname, "..", "docs", "images");
  if (fs.existsSync(imageDirectory)) {
    eleventyConfig.addPassthroughCopy({ [imageDirectory]: "docs/images" });
  }

  return {
    dir: {
      input: "src",
      includes: "_includes",
      output: "_site"
    },
    pathPrefix: "/larpcraft/",
    templateFormats: ["njk", "11ty.js"],
    htmlTemplateEngine: "njk",
    markdownTemplateEngine: "njk"
  };
};
