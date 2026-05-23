const { chromium } = require('playwright');
const fs = require('fs');
const path = require('path');

async function exportDrawioToJpg(inputFile, outputFile) {
  const browser = await chromium.launch({ headless: true });
  const page = await browser.newPage({
    viewport: { width: 1920, height: 1080 }
  });
  
  const absolutePath = path.resolve(inputFile);
  const fileContent = fs.readFileSync(absolutePath, 'utf8');
  
  const encodedXml = encodeURIComponent(fileContent);
  const url = `https://app.diagrams.net/?ui=sketch&edit=_blank#R${encodedXml}`;
  
  console.log(`正在处理: ${inputFile}`);
  console.log('正在加载页面...');
  
  await page.goto(url, { waitUntil: 'networkidle', timeout: 120000 });
  await page.waitForTimeout(5000);
  
  console.log('正在导出为JPG...');
  
  await page.screenshot({
    path: outputFile,
    fullPage: true,
    type: 'jpeg',
    quality: 100,
    scale: 'device'
  });
  
  console.log(`✓ 已保存到: ${outputFile}`);
  await browser.close();
}

async function main() {
  const files = [
    { input: '图3-5_顶层数据流图.drawio', output: '图3-5_顶层数据流图_修改版.jpg' },
    { input: '图4-1_系统总体架构图.drawio', output: '图4-1_系统总体架构图_修改版.jpg' }
  ];
  
  for (const file of files) {
    try {
      await exportDrawioToJpg(file.input, file.output);
    } catch (error) {
      console.error(`✗ ${file.input} 转换失败:`, error.message);
    }
  }
}

main().catch(console.error);