# Build stage
FROM node:26-slim AS builder
WORKDIR /app
COPY package.json ./
# The pnpm release package.json pins as its packageManager
RUN npm install -g "$(node -p 'require("./package.json").packageManager')"
COPY pnpm-lock.yaml ./
RUN pnpm install
COPY . .
RUN pnpm run build

# Production stage
FROM node:26-slim
RUN groupmod -g 999 node && usermod -u 999 -g 999 node
USER node
WORKDIR /app
# Copy only what we need, maintaining the same entityDefinition as dev
COPY --from=builder /app/dist ./dist
COPY --from=builder /app/package.json ./
COPY --from=builder /app/pnpm-lock.yaml ./
USER root
RUN npm install -g "$(node -p 'require("./package.json").packageManager')"
USER node
RUN pnpm install --prod
ENV NODE_ENV=production
CMD ["node", "./dist/main.mjs"]
