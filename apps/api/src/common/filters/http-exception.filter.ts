import {
  ExceptionFilter,
  Catch,
  ArgumentsHost,
  HttpException,
  HttpStatus,
  Logger,
} from '@nestjs/common';
import { Request, Response } from 'express';

@Catch()
export class HttpExceptionFilter implements ExceptionFilter {
  private readonly logger = new Logger(HttpExceptionFilter.name);

  catch(exception: unknown, host: ArgumentsHost) {
    const ctx = host.switchToHttp();
    const response = ctx.getResponse<Response>();
    const request = ctx.getRequest<Request>();

    const status =
      exception instanceof HttpException
        ? exception.getStatus()
        : HttpStatus.INTERNAL_SERVER_ERROR;

    const exceptionResponse =
      exception instanceof HttpException
        ? exception.getResponse()
        : { message: 'Internal server error' };

    const rawMessage: unknown =
      typeof exceptionResponse === 'string'
        ? exceptionResponse
        : 'message' in exceptionResponse
          ? exceptionResponse.message
          : 'Something went wrong';
    const message = Array.isArray(rawMessage) ? rawMessage[0] : rawMessage;

    // Kode mesin opsional, mis. DEVICE_REMOVED, supaya klien tidak menebak dari teks pesan
    const code = (exceptionResponse as { code?: unknown }).code;

    if (status >= 500) {
      this.logger.error(
        `${request.method} ${request.url} — ${status}: ${message}`,
        exception instanceof Error ? exception.stack : undefined,
      );
    }

    response.status(status).json({
      success: false,
      data: null,
      message,
      ...(typeof code === 'string' ? { code } : {}),
      statusCode: status,
      timestamp: new Date().toISOString(),
      path: request.url,
    });
  }
}
