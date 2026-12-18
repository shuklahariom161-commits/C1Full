export const STUDENT_EMAIL_DOMAIN = 'mitsgwl.ac.in';
export const FACULTY_ALUMNI_EMAIL_DOMAIN = 'mitsgwalior.in';

const EMAIL_REGEX = /^[a-z0-9+_.-]+@[a-z0-9.-]+\.[a-z]{2,}$/;

export function normalizeEmail(rawEmail: string): string {
  return rawEmail.trim().toLowerCase();
}

export function isValidEmailFormat(email: string): boolean {
  const normalized = normalizeEmail(email);
  return EMAIL_REGEX.test(normalized);
}

export function extractEmailDomain(email: string): string {
  const normalized = normalizeEmail(email);
  const atIndex = normalized.lastIndexOf('@');
  if (atIndex <= 0 || atIndex === normalized.length - 1) {
    return '';
  }
  return normalized.slice(atIndex + 1);
}

export function isCampusEmailDomain(email: string): boolean {
  if (!isValidEmailFormat(email)) {
    return false;
  }
  const domain = extractEmailDomain(email);
  return domain === STUDENT_EMAIL_DOMAIN || domain === FACULTY_ALUMNI_EMAIL_DOMAIN;
}
