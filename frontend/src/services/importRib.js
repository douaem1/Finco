const TAILLE_MAX_FICHIER = 10 * 1024 * 1024;
const PAGES_PDF_MAX = 5;

function cleRibValide(rib) {
  if (!/^\d{24}$/.test(rib)) return false;
  const corps = BigInt(rib.slice(0, 22));
  const reste = (corps * 100n) % 97n;
  const cle = reste === 0n ? 97n : 97n - reste;
  return String(cle).padStart(2, '0') === rib.slice(22);
}

export function extraireCandidatsRib(texte, source) {
  const candidats = new Map();
  const ajouter = (rib) => {
    if (!/^\d{24}$/.test(rib)) return;
    const existant = candidats.get(rib);
    candidats.set(rib, {
      rib,
      source: existant?.source === source ? source : 'QR et document',
      cleValide: cleRibValide(rib),
    });
  };

  for (const match of texte.matchAll(/\bMA(\d{26})\b/gi)) {
    ajouter(match[1].slice(2));
  }
  for (const match of texte.matchAll(/(^|[^\d])((?:\d[\s.\u00a0-]*){24})(?!\d)/g)) {
    ajouter(match[2].replace(/\D/g, ''));
  }

  return [...candidats.values()];
}

function verifierFichier(file) {
  if (file.size > TAILLE_MAX_FICHIER) {
    throw new Error('Le fichier dépasse la limite de 10 Mo.');
  }
  const extension = file.name.split('.').pop()?.toLowerCase();
  if (!['pdf', 'png', 'jpg', 'jpeg', 'webp'].includes(extension)) {
    throw new Error('Formats acceptés : PDF, JPG, PNG ou WEBP.');
  }
}

async function creerTravailOCR(onProgress) {
  const { createWorker } = await import('tesseract.js');
  const worker = await createWorker('eng', 1, {
    logger: ({ status, progress }) => {
      if (status === 'recognizing text') {
        onProgress(`Lecture du document : ${Math.round(progress * 100)} %`);
      }
    },
  });
  try {
    await worker.setParameters({
      tessedit_char_whitelist: '0123456789ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz.- ',
    });
    return worker;
  } catch (error) {
    await worker.terminate();
    throw error;
  }
}

async function lirePDF(file, onProgress) {
  const [{ getDocument, GlobalWorkerOptions }, workerUrl] = await Promise.all([
    import('pdfjs-dist'),
    import('pdfjs-dist/build/pdf.worker.min.mjs?url'),
  ]);
  GlobalWorkerOptions.workerSrc = workerUrl.default;

  const documentPdf = await getDocument({ data: new Uint8Array(await file.arrayBuffer()) }).promise;
  try {
    if (documentPdf.numPages > PAGES_PDF_MAX) {
      throw new Error(`Le PDF contient plus de ${PAGES_PDF_MAX} pages. Importez un extrait plus court.`);
    }

    let texte = '';
    const pages = [];
    for (let numero = 1; numero <= documentPdf.numPages; numero += 1) {
      onProgress(`Lecture de la page ${numero} sur ${documentPdf.numPages}`);
      const page = await documentPdf.getPage(numero);
      const contenu = await page.getTextContent();
      const textePage = contenu.items.map((item) => ('str' in item ? item.str : '')).join(' ');
      texte += ` ${textePage}`;
      pages.push(page);
    }

    const candidatsTexte = extraireCandidatsRib(texte, 'PDF');
    if (candidatsTexte.length) return candidatsTexte;

    const worker = await creerTravailOCR(onProgress);
    try {
      const candidats = new Map();
      for (let index = 0; index < pages.length; index += 1) {
        onProgress(`Analyse de la page ${index + 1} sur ${pages.length}`);
        const page = pages[index];
        const viewportInitial = page.getViewport({ scale: 1 });
        const scale = Math.min(1.5, 2600 / Math.max(viewportInitial.width, viewportInitial.height));
        const viewport = page.getViewport({ scale });
        const canvas = document.createElement('canvas');
        canvas.width = Math.ceil(viewport.width);
        canvas.height = Math.ceil(viewport.height);
        const context = canvas.getContext('2d');
        if (!context) throw new Error('Impossible de préparer la page pour la lecture.');
        await page.render({ canvas, canvasContext: context, viewport }).promise;
        const resultat = await worker.recognize(canvas);
        for (const candidat of extraireCandidatsRib(resultat.data.text, 'PDF scanné')) {
          candidats.set(candidat.rib, candidat);
        }
        canvas.width = 0;
        canvas.height = 0;
      }
      return [...candidats.values()];
    } finally {
      await worker.terminate();
    }
  } finally {
    await documentPdf.destroy();
  }
}

async function lireImage(file, onProgress) {
  const bitmap = await createImageBitmap(file);
  try {
    const candidatsQR = [];
    let erreurQR = false;
    if ('BarcodeDetector' in window) {
      try {
        const detecteur = new window.BarcodeDetector({ formats: ['qr_code'] });
        const codes = await detecteur.detect(bitmap);
        for (const code of codes) {
          candidatsQR.push(...extraireCandidatsRib(code.rawValue, 'QR code'));
        }
      } catch {
        erreurQR = true;
      }
    }
    if (candidatsQR.length) return candidatsQR;

    const canvas = document.createElement('canvas');
    const facteur = Math.min(1, 2600 / Math.max(bitmap.width, bitmap.height));
    canvas.width = Math.ceil(bitmap.width * facteur);
    canvas.height = Math.ceil(bitmap.height * facteur);
    const context = canvas.getContext('2d');
    if (!context) throw new Error('Impossible de préparer l’image pour la lecture.');
    context.drawImage(bitmap, 0, 0, canvas.width, canvas.height);

    onProgress(erreurQR
      ? 'QR code non lisible, tentative de lecture du document…'
      : 'Préparation de la lecture…');
    const worker = await creerTravailOCR(onProgress);
    try {
      const resultat = await worker.recognize(canvas);
      return extraireCandidatsRib(resultat.data.text, 'Image');
    } finally {
      await worker.terminate();
      canvas.width = 0;
      canvas.height = 0;
    }
  } finally {
    bitmap.close();
  }
}

export async function analyserDocumentRib(file, onProgress = () => {}) {
  verifierFichier(file);
  const extension = file.name.split('.').pop()?.toLowerCase();
  try {
    return extension === 'pdf'
      ? await lirePDF(file, onProgress)
      : await lireImage(file, onProgress);
  } catch (error) {
    if (error instanceof Error && error.message.startsWith('Le PDF contient')) throw error;
    throw new Error('Le document n’a pas pu être lu. Essayez un fichier plus net ou saisissez le RIB manuellement.');
  }
}
