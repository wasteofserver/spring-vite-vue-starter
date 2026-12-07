import '../css/global.css';
import './sidebar.js';
import {sayHello} from "./say_hello.js";


document.documentElement.classList.add('js-enabled');


sayHello("from global");
