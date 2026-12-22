const { handbook } = require("./_data/handbookData.js");

module.exports = class SearchIndex {
  data() {
    return {
      permalink: "search-index.json",
      layout: false,
      eleventyExcludeFromCollections: true
    };
  }

  render() {
    const entries = handbook.map((doc) => ({
      title: doc.title,
      summary: doc.summary,
      url: `/larpcraft/handbook/${doc.slug}/`,
      text: `${doc.summary} ${doc.body.replace(/<[^>]*>/g, " ").replace(/&[a-z]+;/gi, " ")}`
    }));
    return `${JSON.stringify(entries)}\n`;
  }
};
