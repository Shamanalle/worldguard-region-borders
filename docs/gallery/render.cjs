// Run from the repository root with playwright-core and a local Chromium browser.
const path = require('node:path');
const fs = require('node:fs/promises');
const { chromium } = require('playwright-core');
const root = path.resolve(__dirname, '../..');
const { pathToFileURL } = require('node:url');

(async () => {
  const browser = await chromium.launch({executablePath: process.env.CHROME_BIN, headless: true});
  try {
    async function render(source, dest, width, height, hash = '') {
      const p = await browser.newPage({viewport: {width, height}});
      await p.goto(pathToFileURL(path.resolve(__dirname, source)).href + '#' + hash);
      await p.evaluate(async () => {
        await document.fonts.ready;
        await Promise.all([...document.images].map(img => img.decode()));
      });
      const file = path.join(root, dest);
      await fs.mkdir(path.dirname(file), {recursive:true});
      await p.screenshot({path:file, omitBackground:true});
      await p.close();
      console.log(dest);
    }
    if (!process.argv.includes('--gallery')) {
      if (!process.argv.includes('--cover')) {
        await render('icon.html', 'icon.png', 512, 512);
        await fs.copyFile(path.join(root, 'icon.png'),path.join(root, 'common/src/main/resources/assets/regionlens/icon.png'));
        if (process.argv.includes('--icon')) return;
      }
      await render('cover.html', 'docs/images/social-preview.png', 1280, 640);
    }
    for (const id of ['regions','settings','inspect']) {
      await render('gallery.html', 'docs/images/gallery/'+id+'.png', 1600, 900, id);
    }
  } finally { await browser.close(); }
})().catch(err => { console.error(err); process.exitCode = 1; });
