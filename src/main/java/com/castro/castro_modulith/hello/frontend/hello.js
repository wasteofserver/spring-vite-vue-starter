import './hello.css';
import './table.css';
import {createApp} from "vue";
import HelloCounter from "./HelloCounter.vue";
import {sayHello} from "../../common/js/say_hello.js";

const greetButton = document.querySelector('#greet-button');
const greetingMessage = document.querySelector('#greeting-message');
const helloVueApp = document.querySelector('#hello-vue-app');

console.log("on hello page...");

greetButton.addEventListener('click', () => {
    // greetingMessage.textContent = 'Hello from JavaScript!';
    greetingMessage.textContent = "\n" + greetingMessage.textContent + ' Hello!'
});

sayHello("from hello page");

if (helloVueApp) {
    createApp(HelloCounter).mount(helloVueApp);
}
