FROM node:22-bookworm-slim AS base
WORKDIR /app
RUN apt-get update && apt-get install -y --no-install-recommends ca-certificates openssl \
    && rm -rf /var/lib/apt/lists/*

FROM base AS builder
RUN apt-get update && apt-get install -y --no-install-recommends python3 make g++ \
    && rm -rf /var/lib/apt/lists/*
COPY package.json package-lock.json ./
COPY prisma/schema.prisma ./prisma/
RUN npm ci
COPY nest-cli.json tsconfig.json ./
COPY src ./src
RUN ./node_modules/.bin/prisma generate && npm run build && npm prune --omit=dev \
    && ./node_modules/.bin/prisma generate

FROM base AS staging
ENV NODE_ENV=production
COPY --from=builder /app/node_modules ./node_modules
COPY --from=builder /app/dist ./dist
COPY prisma/schema.prisma ./prisma/
COPY prisma/migrations ./prisma/migrations
USER node
RUN test -x node_modules/.bin/prisma && test -f dist/main.js \
    && node -e "require('bcrypt'); require('@prisma/client')"
EXPOSE 3000
CMD ["node", "dist/main.js"]
