import { createApp } from 'vue';
import App from './App.vue';
import { setupAppPlugins } from '@/core/plugins';

const app = createApp(App);

setupAppPlugins(app);
app.mount('#app');
