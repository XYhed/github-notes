// 重庆主题真实图片抓取（Wikimedia Commons 指定文件，人工挑选）
// 用法: node scripts/fetch-chongqing-images.mjs
import fs from 'node:fs';
import path from 'node:path';

const ROOT = path.resolve(process.cwd(), 'frontend/public');
const UA = 'FoodExploreDemo/1.0 (educational demo; contact: demo@example.com)';

// 文件 -> Commons 文件名（不含 File: 前缀）
const files = {
  'images/hero.jpg': 'Hongya Cave 20260507-1.jpg',

  'images/shops/shop-1.jpg': 'Chengdu Hot Pot Yuanyangguo style 2019.jpg',
  'images/shops/shop-1b.jpg': 'A Homestyle Hot Pot Dinner at home.jpg',
  'images/shops/shop-2.jpg': 'Hot pot dinner in Chengdu, China (2019).jpg',
  'images/shops/shop-2b.jpg': 'Beef hot pot.jpg',
  'images/shops/shop-3.jpg': '重庆豌杂面.jpg',
  'images/shops/shop-3b.jpg': 'Chongqing Xiaomian with fried eggs.jpg',
  'images/shops/shop-4.jpg': '重庆小面 - 2024-05-25.jpg',
  'images/shops/shop-4b.jpg': 'Spicy chicken xiaomian-20250327.jpg',
  'images/shops/shop-5.jpg': 'Pork soup.jpg',
  'images/shops/shop-6.jpg': '麻花.jpg',
  'images/shops/shop-6b.jpg': 'Mahua.jpg',
  'images/shops/shop-7.jpg': 'Tangyuan.JPG',
  'images/shops/shop-7b.jpg': 'Hua Shi Bing Fen.jpg',
  'images/shops/shop-8.jpg': 'Mao Xuewang 1.jpg',
  'images/shops/shop-8b.jpg': '辣子鸡.jpg',
  'images/shops/shop-9.jpg': 'Korean.cuisine-Samgyeopsal-01.jpg',
  'images/shops/shop-9b.jpg': 'Grilled eggplant appetizer.jpg',
  'images/shops/shop-10.jpg': 'A Grilled Fish with egg plants and slice vegetables.jpg',
  'images/shops/shop-10b.jpg': "02 Grilled fish and seafood dinner in Canary Islands - Gran Canaria restaurant, marisco mixto a la parrilla.jpg",
  'images/shops/shop-11.jpg': 'Douhua.jpg',
  'images/shops/shop-11b.jpg': '粉蒸肉.jpg',
  'images/shops/shop-12.jpg': '2018 01 LatteArt IMG 0680.JPG',
  'images/shops/shop-12b.jpg': 'A cup of coffee.jpg',

  'images/dishes/dish-1.jpg': 'Beef tripe rice noodle.jpg',
  'images/dishes/dish-2.jpg': 'Fish balls and Octopus Balls at Hot Pot day.jpg',
  'images/dishes/dish-3.jpg': 'Hot pot broth 2026-10-25 1.jpg',
  'images/dishes/dish-4.jpg': 'Raw beef slices.jpg',
  'images/dishes/dish-5.jpg': 'A plate with lamb meats.jpg',
  'images/dishes/dish-6.jpg': 'Buom Buom 005.jpg',
  'images/dishes/dish-7.jpg': 'Wanzamian.jpg',
  'images/dishes/dish-8.jpg': 'Food at Huangcheng Noodle House.jpg',
  'images/dishes/dish-9.jpg': 'ChongQing Noodles, Sucrépicé, Paris 001.jpg',
  'images/dishes/dish-10.jpg': 'Wonton 1.JPG',
  'images/dishes/dish-11.jpg': 'Pork soup.jpg',
  'images/dishes/dish-12.jpg': 'Mahua.jpg',
  'images/dishes/dish-13.jpg': '麻花.jpg',
  'images/dishes/dish-14.jpg': 'Tangyuan in box.JPG',
  'images/dishes/dish-15.jpg': 'Hua Shi Bing Fen.jpg',
  'images/dishes/dish-16.jpg': 'Chongqing-style boiled blood curd (Mao Xuewang).jpg',
  'images/dishes/dish-17.jpg': 'La Zi Ji (Chicken with Chiles) (2269517013).jpg',
  'images/dishes/dish-18.jpg': 'Grilled eggplant appetizer.jpg',
  'images/dishes/dish-19.jpg': 'Korean.cuisine-Samgyeopsal-01.jpg',
  'images/dishes/dish-20.jpg': 'A Grilled Fish with egg plants and slice vegetables.jpg',
  'images/dishes/dish-21.jpg': '-food, meat- BBQ Pork Ribs and potato salad (50078700982).jpg',
  'images/dishes/dish-22.jpg': 'Douhua.jpg',
  'images/dishes/dish-23.jpg': '粉蒸肉.jpg',
  'images/dishes/dish-24.jpg': '2018 01 LatteArt IMG 0680.JPG',
  'images/dishes/dish-25.jpg': 'A serving of tiramisu dusted with cacao.jpg',

  'images/notes/note-1.jpg': 'Hongya Cave 20260507-2.jpg',
  'images/notes/note-1b.jpg': 'Hongya Cave at night 20251027 (1).jpg',
  'images/notes/note-2.jpg': '重庆小面 - 2024-05-25.jpg',
  'images/notes/note-3.jpg': 'Hot pot 2.jpg',
  'images/notes/note-4.jpg': 'Tangyuan in box.JPG',
  'images/notes/note-5.jpg': 'Pork soup.jpg',
  'images/notes/note-6.jpg': 'A cup of coffee.jpg',
  'images/notes/note-7.jpg': "02 Grilled fish and seafood dinner in Canary Islands - Gran Canaria restaurant, marisco mixto a la parrilla.jpg",
  'images/notes/note-8.jpg': '麻花.jpg',
  'images/notes/note-9.jpg': 'Mao Xuewang 1.jpg',
  'images/notes/note-9b.jpg': '辣子鸡.jpg',
  'images/notes/note-10.jpg': 'Korean.cuisine-Samgyeopsal-01.jpg',
  'images/notes/note-11.jpg': 'Douhua.jpg',
  'images/notes/note-12.jpg': 'Chongqing Xiaomian with fried eggs.jpg',
  'images/notes/note-13.jpg': 'Hot pot broth 2026-10-25 1.jpg',
};

const avatars = {
  'images/avatars/avatar-1.jpg': 'male/11',
  'images/avatars/avatar-2.jpg': 'female/12',
  'images/avatars/avatar-3.jpg': 'male/13',
  'images/avatars/avatar-4.jpg': 'female/14',
  'images/avatars/avatar-5.jpg': 'female/15',
  'images/avatars/avatar-6.jpg': 'male/16',
  'images/avatars/avatar-7.jpg': 'female/17',
  'images/avatars/avatar-8.jpg': 'male/18',
};

const sleep = (ms) => new Promise((r) => setTimeout(r, ms));

async function dl(url, out, tries = 4) {
  for (let i = 0; i < tries; i++) {
    try {
      const r = await fetch(url, { headers: { 'User-Agent': UA }, signal: AbortSignal.timeout(40000) });
      if (r.status === 429) { await sleep(15000); continue; }
      if (!r.ok) throw new Error('http ' + r.status);
      const buf = Buffer.from(await r.arrayBuffer());
      if (buf.length < 8000) throw new Error('too small ' + buf.length);
      fs.mkdirSync(path.dirname(out), { recursive: true });
      fs.writeFileSync(out, buf);
      return buf.length;
    } catch (e) {
      if (i === tries - 1) throw e;
      await sleep(4000);
    }
  }
}

const credits = [];
const failed = [];

for (const [file, title] of Object.entries(files)) {
  const out = path.join(ROOT, file);
  const url = 'https://commons.wikimedia.org/wiki/Special:FilePath/' +
    encodeURIComponent(title.replace(/ /g, '_')) + '?width=1400';
  try {
    const bytes = await dl(url, out);
    credits.push({ file, title, page: 'https://commons.wikimedia.org/wiki/File:' + encodeURIComponent(title.replace(/ /g, '_')), bytes });
    console.log(`OK   ${file} <- ${title} (${bytes})`);
  } catch (e) {
    failed.push([file, title, e.message]);
    console.log(`FAIL ${file} <- ${title}: ${e.message}`);
  }
  await sleep(900);
}

for (const [file, idx] of Object.entries(avatars)) {
  const out = path.join(ROOT, file);
  try {
    const bytes = await dl('https://xsgames.co/randomusers/assets/avatars/' + idx + '.jpg', out);
    credits.push({ file, title: 'xsgames randomuser ' + idx, bytes });
    console.log(`OK   ${file} <- avatar ${idx} (${bytes})`);
  } catch (e) {
    failed.push([file, 'avatar ' + idx, e.message]);
    console.log(`FAIL ${file}: ${e.message}`);
  }
  await sleep(500);
}

fs.writeFileSync(path.join(ROOT, 'images/_credits.json'), JSON.stringify({ credits, failed }, null, 2));
console.log(`\n完成 ${credits.length}，失败 ${failed.length}`);
