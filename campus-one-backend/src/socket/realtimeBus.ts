import type { Server } from 'socket.io';

let ioInstance: Server | null = null;

export function registerSocketServer(io: Server): void {
  ioInstance = io;
}

export function unregisterSocketServer(): void {
  ioInstance = null;
}

export function getSocketServer(): Server | null {
  return ioInstance;
}

export function emitToRoom(room: string, event: string, payload: unknown): void {
  if (!ioInstance) return;
  ioInstance.to(room).emit(event, payload);
}

export function emitToAllAuthenticated(event: string, payload: unknown): void {
  if (!ioInstance) return;
  ioInstance.emit(event, payload);
}
