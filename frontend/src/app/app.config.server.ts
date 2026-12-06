import { mergeApplicationConfig, ApplicationConfig } from '@angular/core';
import { provideServerRendering, withRoutes } from '@angular/ssr';
import { appConfig } from './app.config';
import { API_BASE_URL_TOKEN } from './config/api-config';
import { resolveServerApiBaseUrl } from './config/server-api-config';
import { serverRoutes } from './app.routes.server';

const serverConfig: ApplicationConfig = {
  providers: [
    { provide: API_BASE_URL_TOKEN, useFactory: () => resolveServerApiBaseUrl(process.env['API_INTERNAL_URL']) },
    provideServerRendering(withRoutes(serverRoutes))
  ]
};

export const config = mergeApplicationConfig(appConfig, serverConfig);
