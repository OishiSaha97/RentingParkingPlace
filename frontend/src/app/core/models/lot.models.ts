export type LotStatus = 'PENDING' | 'APPROVED' | 'REJECTED' | 'DELETED';
export type SlotType = 'STANDARD' | 'EV' | 'DISABLED';

export interface SlotResponse {
  id: number;
  slotNumber: string;
  type: SlotType;
  active: boolean;
}

export interface LotImageResponse {
  id: number;
  fileName: string;
  originalName: string;
  contentType: string;
  sizeBytes: number;
  url: string;
  createdAt: string;
}

export interface LotResponse {
  id: number;
  ownerId: number;
  ownerName: string;
  name: string;
  description?: string;
  address: string;
  city: string;
  latitude: number;
  longitude: number;
  pricePerHour: number;
  openingTime?: string;
  closingTime?: string;
  open24h: boolean;
  covered: boolean;
  evCharging: boolean;
  timezone: string;
  status: LotStatus;
  rejectReason?: string;
  hasPendingChanges?: boolean;
  pendingChanges?: LotRequest | null;
  totalSlots: number;
  activeSlots: number;
  images: LotImageResponse[];
  createdAt: string;
  updatedAt: string;
}

export interface LotSearchItemResponse {
  id: number;
  name: string;
  address: string;
  city: string;
  latitude: number;
  longitude: number;
  pricePerHour: number;
  covered: boolean;
  evCharging: boolean;
  open24h: boolean;
  distanceKm: number;
  totalSlots: number;
  availableSlotsNow: number;
  mainImageUrl?: string;
}

export interface LotDetailResponse {
  id: number;
  name: string;
  description?: string;
  address: string;
  city: string;
  latitude: number;
  longitude: number;
  pricePerHour: number;
  openingTime?: string;
  closingTime?: string;
  open24h: boolean;
  covered: boolean;
  evCharging: boolean;
  timezone: string;
  totalSlots: number;
  availableSlotsNow: number;
  images: LotImageResponse[];
}

export interface LotRequest {
  name: string;
  description?: string;
  address: string;
  city: string;
  latitude: number;
  longitude: number;
  pricePerHour: number;
  totalSlots?: number;
  openingTime?: string | null;
  closingTime?: string | null;
  open24h: boolean;
  covered: boolean;
  evCharging: boolean;
  timezone: string;
}

export interface LotSearchParams {
  lat: number;
  lng: number;
  radiusKm?: number;
  q?: string;
  minPrice?: number | null;
  maxPrice?: number | null;
  covered?: boolean | null;
  evCharging?: boolean | null;
  open24h?: boolean | null;
  sort?: 'distance' | 'price' | 'name';
  dir?: 'asc' | 'desc';
  page?: number;
  size?: number;
}
