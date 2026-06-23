# payment-processor-gateway

## about-the-project

## first-api-version

i decided to take this challenge to learn more about programming by myself and about the limitations of an application based on how it is designed.

on this first version of the api. i planned to create only the basics so that the application could compile,execute and finish the flow.
so, on short words, it has no asyncronous. it is just a simple redirect for the /payments endpoint and a get for summary and double check of the test script.

the difference is that, even that already exists, as a learning pourpose i created my own circuit breaker, with a lot of flaws (not intencionally)


### the-testing
it had failed a lot on the load testing with k6.

on the standard settings, with about 500 requests per second, the application torn appart.

and why? that's simple, there`s no queue manager what so ever, or even an async processing, nothing like that.
no even a plan to recover or store (queue) the requests when both servers (default and fallback) fail at the same time.

the application was interrupted as it was receiving much more request than what it could handle.

the first light i saw when i set the MAX_REQUEST enviroment variable of the script to 50 requests (only 10% of the original thoughput setting)

and yet, of the 1283 requests, 167 failed.

of this one, strugling with thread blocking, a problem with consistency on the summary of payments, cause a difference of 333 of payments non registered on my backend. with led it to a penalty of 35% of my profit...

### final-results

if this was the profit of my company, for sure I WILL DECLARE BANKRUPTCY (the office reference)

my profit was only $9261.58, it is tiny compared to the winner of the challenge witch has acomplished almost 2 million of profit...

### learnings-of-the-process

### next-steps

- add load balancer
- add async processing with queues
- improve circuit breaker


### how to run
