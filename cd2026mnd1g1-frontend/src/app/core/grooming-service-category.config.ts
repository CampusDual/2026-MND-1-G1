import {
  LucideDroplets,
  LucidePawPrint,
  LucideScissors,
  LucideShieldCheck,
  LucideSparkles,
  LucideIconData
} from '@lucide/angular';

export type GroomingServiceCategoryId = 'bath' | 'cut' | 'hygiene' | 'treatments' | 'other';

export interface GroomingServiceCategory {
  id: GroomingServiceCategoryId;
  title: string;
  icon: LucideIconData;
}

export const GROOMING_SERVICE_CATEGORIES: ReadonlyArray<GroomingServiceCategory> = [
  { id: 'bath', title: 'Baño', icon: LucideDroplets.icon },
  { id: 'cut', title: 'Corte', icon: LucideScissors.icon },
  { id: 'hygiene', title: 'Higiene y cuidados', icon: LucideSparkles.icon },
  { id: 'treatments', title: 'Tratamientos', icon: LucideShieldCheck.icon },
  { id: 'other', title: 'Otros', icon: LucidePawPrint.icon }
];

const serviceCategoryByName: Readonly<Record<string, GroomingServiceCategoryId>> = {
  'Baño e higiene básica': 'bath',
  'Baño y secado': 'bath',
  'Baño, secado y cepillado': 'bath',
  'Baño higiénico y secado': 'bath',
  'Baño medicado (dermatológico)': 'bath',
  'Corte de pelo completo': 'cut',
  'Corte de pelo según raza': 'cut',
  'Corte de raza / Tijera completo': 'cut',
  'Corte de higiene (zona íntima, patas y cara)': 'cut',
  'Corte de uñas': 'hygiene',
  'Limpieza de oídos': 'hygiene',
  'Limpieza dental': 'hygiene',
  'Limpieza de glándulas anales': 'hygiene',
  'Hidratación de pelo y almohadillas': 'hygiene',
  'Deslanado (stripping)': 'treatments',
  'Deslanado y cuidado de manto': 'treatments',
  'Tratamiento antipulgas y garrapatas': 'treatments'
};

export function getGroomingServiceCategoryId(name: string): GroomingServiceCategoryId {
  return serviceCategoryByName[name] ?? 'other';
}

export function getGroomingServiceCategoryIcon(name: string): LucideIconData {
  const categoryId: GroomingServiceCategoryId = getGroomingServiceCategoryId(name);
  return GROOMING_SERVICE_CATEGORIES.find((category: GroomingServiceCategory) =>
    category.id === categoryId)?.icon ?? LucidePawPrint.icon;
}
