export type BookingStatus = 'CONFIRMED' | 'CHECKED_IN' | 'COMPLETED' | 'CANCELLED' | 'EXPIRED';

export interface BookingRequest {
  lotId: number;
  startTime: string;
  endTime: string;
  vehiclePlate: string;
}

export interface AvailabilityResponse {
  totalSlots: number;
  freeSlots: number;
}

export interface BookingResponse {
  id: number;
  bookingCode: string;
  lotId: number;
  lotName: string;
  lotAddress: string;
  lotCity: string;
  lotLatitude: number;
  lotLongitude: number;
  slotId: number;
  slotNumber: string;
  userId: number;
  driverName: string;
  driverEmail: string;
  vehiclePlate: string;
  startTime: string;
  endTime: string;
  totalPrice: number;
  status: BookingStatus;
  createdAt: string;
  cancelledAt?: string;
  checkedInAt?: string;
}
