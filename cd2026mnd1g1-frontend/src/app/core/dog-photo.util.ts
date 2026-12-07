const DOG_PHOTO_FILENAMES: Readonly<Record<number, string>> = {
  1: 'LabradorRetriever2.jpg',
  2: 'YorkshireTerrier1.jpg',
  3: 'PastorAleman1.jpg',
  4: 'Mestizo1.jpg',
  5: 'Chihuahua.jpg',
  6: 'GoldenRetriever1.jpg',
  7: 'Mestizo4.jpg',
  8: 'BulldogFrances.jpg',
  9: 'Beagle.jpg',
  10: 'LabradorRetriever3.jpg',
  11: 'CanicheToy.jpg',
  12: 'Boxer.jpg',
  13: 'BorderCollie.jpg',
  14: 'BichonMaltes.jpg',
  15: 'MastinEspanol.jpg',
  16: 'Mestizo2.jpg',
  17: 'CockerSpaniel.jpg',
  18: 'Podenco.jpg',
  19: 'Pomerania.jpg',
  20: 'PastorAleman2.jpg',
  21: 'Mestizo6.jpg',
  22: 'Teckel.jpg',
  23: 'LabradorRetriever1.jpg',
  24: 'SchnauzerMiniatura.jpg',
  25: 'AmericanStaffordshireTerrier.jpg',
  26: 'Mestizo5.jpg',
  27: 'JackRussellTerrier.jpg',
  28: 'GoldenRetriever1.jpg',
  29: 'BodegueroAndaluz.jpg',
  30: 'Mestizo3.jpg'
};

/**
 * Devuelve la ruta pública de la foto compartida asignada a la ficha del perro.
 */
export function getSharedDogPhotoUrl(dogId: number): string {
  const filename: string = DOG_PHOTO_FILENAMES[dogId] ?? `${dogId}.jpg`;
  return `/images/perros/${filename}`;
}
