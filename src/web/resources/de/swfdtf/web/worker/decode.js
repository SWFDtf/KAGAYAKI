// KAGAYAKI PNG-Dekodierung (#5517), gemeinsam für Worker und Haupt-Thread-Vergleich. Vorrang hat ImageDecoder
// (WebCodecs): Firefox arbeitet createImageBitmap über alle Worker hinweg nacheinander ab.
// Firefox löst ImageDecoder.decode() gelegentlich nie auf (beobachtet in frischen Workern): nach 250 ms wird mit
// einem neuen Dekoder wiederholt und mitgezählt.
async function kagayakiDecode(bytes, output, target) {
  for (let attempt = 0; attempt < 5; attempt++) {
    let timer;
    const late = new Promise(resolve => { timer = setTimeout(() => resolve(false), 250); });
    const done = await Promise.race([kagayakiDecodeOnce(bytes, output, target).then(() => true), late]);
    clearTimeout(timer);
    if (done) { return; }
    self.kagayakiRetries = (self.kagayakiRetries || 0) + 1;
  }
  throw new Error('Dekodierung antwortet nicht');
}

async function kagayakiDecodeOnce(bytes, output, target) {
  if (typeof ImageDecoder === 'undefined') {
    const bitmap = await createImageBitmap(new Blob([bytes], { type: 'image/png' }),
      { premultiplyAlpha: 'none', colorSpaceConversion: 'none' });
    const context = new OffscreenCanvas(bitmap.width, bitmap.height).getContext('2d', { willReadFrequently: true });
    context.drawImage(bitmap, 0, 0);
    output.set(context.getImageData(0, 0, bitmap.width, bitmap.height).data, target);
    bitmap.close();
    return;
  }
  const decoder = new ImageDecoder({ data: bytes, type: 'image/png', premultiplyAlpha: 'none',
    colorSpaceConversion: 'none' });
  const { image } = await decoder.decode();
  const format = image.format;
  if (!/^(RGB|BGR)[AX]$/.test(format)) { throw new Error('Pixelformat ' + format); }
  const pixels = new Uint8Array(image.allocationSize());
  await image.copyTo(pixels);
  if (pixels.length !== image.codedWidth * image.codedHeight * 4) { throw new Error('Zeilenabstand'); }
  if (format.startsWith('BGR')) {
    for (let i = 0; i < pixels.length; i += 4) {
      const blue = pixels[i];
      pixels[i] = pixels[i + 2];
      pixels[i + 2] = blue;
    }
  }
  output.set(pixels, target);
  image.close();
  decoder.close();
}
