# Semana 17 - imagen del frontend: Angular compilado y servido por Nginx.

# ETAPA 1: compilar Angular para produccion.
FROM node:24-alpine AS build
WORKDIR /site
COPY package.json package-lock.json ./
RUN npm ci
COPY . .
# environment.ts (produccion) usa apiUrl "/api": Nginx la reenvia al backend.
RUN npm run build

# ETAPA 2: publicar solo los archivos estaticos con Nginx.
FROM nginx:1.28-alpine
COPY nginx.conf /etc/nginx/conf.d/default.conf
COPY --from=build /site/dist/frontend/browser/ /usr/share/nginx/html/
# El proyecto tiene SSR configurado y, con RenderMode.Client, Angular genera
# index.csr.html en vez de index.html. Nginx necesita index.html.
RUN if [ -f /usr/share/nginx/html/index.csr.html ]; then \
      mv /usr/share/nginx/html/index.csr.html /usr/share/nginx/html/index.html; \
    fi
EXPOSE 80
