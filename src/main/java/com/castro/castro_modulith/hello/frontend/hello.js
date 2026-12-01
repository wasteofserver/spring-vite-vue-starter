import './hello.css';
import './table.css';
import {sayHello} from "../../../../../../resources/static/js/say_hello.js";

const greetButton = document.querySelector('#greet-button');
const greetingMessage = document.querySelector('#greeting-message');

console.log("on hello page");

greetButton.addEventListener('click', () => {
    // greetingMessage.textContent = 'Hello from JavaScript!';
    greetingMessage.textContent = "\n" + greetingMessage.textContent + ' Hello!'
});

sayHello("from hello page");
