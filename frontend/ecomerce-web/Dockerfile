FROM node:22-bookworm-slim

RUN apt-get update \
    && apt-get install -y --no-install-recommends git ca-certificates \
    && rm -rf /var/lib/apt/lists/* \
    && corepack enable && corepack prepare pnpm@11.24.0 --activate

WORKDIR /app

COPY . .
RUN pnpm install --frozen-lockfile && pnpm build

ENV HOST=0.0.0.0 \
    PORT=3000 \
    NITRO_HOST=0.0.0.0 \
    NITRO_PORT=3000 \
    NODE_ENV=production

EXPOSE 3000
CMD ["node", ".output/server/index.mjs"]
