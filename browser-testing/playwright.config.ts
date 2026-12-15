import {defineConfig} from "@playwright/test";

export default defineConfig({
    testDir: `./test`,

    use: {
        browserName: 'chromium',
        baseURL: 'http://localhost:8080',
        headless: false,
        trace: 'retain-on-failure',
    },

    projects: [
        {
            name: 'chromium',
            use: {
                browserName: 'chromium',
            }
        }
    ]
})