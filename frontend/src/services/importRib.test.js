import assert from 'node:assert/strict';
import test from 'node:test';
import { extraireCandidatsRib } from './importRib.js';

test('extrait un RIB marocain écrit par groupes de trois chiffres', () => {
  const candidats = extraireCandidatsRib('RIB : 011 780 000 012 345 678 901 234', 'PDF');

  assert.equal(candidats.length, 1);
  assert.equal(candidats[0].rib, '011780000012345678901234');
});

test('convertit un IBAN marocain en RIB', () => {
  const candidats = extraireCandidatsRib('MA00' + '011780000012345678901234', 'QR code');

  assert.equal(candidats.length, 1);
  assert.equal(candidats[0].rib, '011780000012345678901234');
});

test('ignore les fragments incomplets et déduplique les RIB identiques', () => {
  const rib = '011780000012345678901234';
  const candidats = extraireCandidatsRib(`12345678901234567890123 ${rib} ${rib}`, 'Image');

  assert.equal(candidats.length, 1);
  assert.equal(candidats[0].rib, rib);
});

test('signale la validité de la clé de contrôle', () => {
  const [candidat] = extraireCandidatsRib('123456789012345678901234', 'PDF');

  assert.equal(candidat.cleValide, true);
});
