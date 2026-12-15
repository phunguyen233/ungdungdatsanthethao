const { taoApp } = require('./app');

const port = Number(process.env.PORT) || 3000;
taoApp().listen(port, () => console.log(`datsanthethao-api chạy ở cổng ${port}`));
