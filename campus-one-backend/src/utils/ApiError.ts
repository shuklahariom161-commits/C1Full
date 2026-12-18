export interface FieldValidationDetail {
  field: string;
  message: string;
}

export class ApiError extends Error {
  public readonly statusCode: number;
  public readonly errorCode: string;
  public readonly errors?: FieldValidationDetail[];
  public readonly isOperational: boolean;

  constructor(
    statusCode: number,
    message: string,
    errorCode = 'API_ERROR',
    errors?: FieldValidationDetail[],
    isOperational = true,
  ) {
    super(message);
    this.statusCode = statusCode;
    this.errorCode = errorCode;
    this.errors = errors;
    this.isOperational = isOperational;
    Object.setPrototypeOf(this, new.target.prototype);
  }

  static badRequest(
    message: string,
    errorCode = 'BAD_REQUEST',
    errors?: FieldValidationDetail[],
  ): ApiError {
    return new ApiError(400, message, errorCode, errors);
  }

  static unauthorized(message = 'Authentication required.', errorCode = 'UNAUTHORIZED'): ApiError {
    return new ApiError(401, message, errorCode);
  }

  static forbidden(message = 'Access denied.', errorCode = 'FORBIDDEN'): ApiError {
    return new ApiError(403, message, errorCode);
  }

  static notFound(message = 'Resource not found.', errorCode = 'NOT_FOUND'): ApiError {
    return new ApiError(404, message, errorCode);
  }

  static conflict(message: string, errorCode = 'CONFLICT'): ApiError {
    return new ApiError(409, message, errorCode);
  }

  static badGateway(message = 'Upstream service error.', errorCode = 'BAD_GATEWAY'): ApiError {
    return new ApiError(502, message, errorCode);
  }

  static internal(message = 'An unexpected server error occurred.'): ApiError {
    return new ApiError(500, message, 'INTERNAL_SERVER_ERROR', undefined, false);
  }
}
