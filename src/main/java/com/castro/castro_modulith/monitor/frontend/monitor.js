import './monitor.css';
import {sayHello} from "../../common/js/say_hello.js";

console.log("on monitor page");

const greetButton = document.querySelector('#monitor-greet-button');
const greetingMessage = document.querySelector('#greeting-message');
greetButton.addEventListener('click', () => {
    // greetingMessage.textContent = 'Hello from JavaScript!';
    greetingMessage.textContent = "\n" + greetingMessage.textContent + ' Hello from monitor page'
});

sayHello("from monitor page");
