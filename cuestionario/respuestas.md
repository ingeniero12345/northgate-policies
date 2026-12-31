# Answers

Write each answer under the block with the same id. Decision first, then reasoning. Do not copy the scenario back; use its figures and constraints.

---

## Q01
*About 200 words.*

First, I would divide the team, so each developer has one clear task.
Developer 1 would work on the database and create a solution. One option is a new index with customer_id, created_at in descending order, and status. This person would test the query in a controlled development environment.
Developer 2 would look for the root cause of the problem. We need to understand why the screen suddenly became slow, even though there was no deployment.
Developer 3 would be responsible for the demo. This person would choose the demo data carefully, to make sure that the screen responds quickly and there are no delays.
What would I not do?
I would not put any solution into production before the demo. A last-minute change could create new problems, and that risk is too high.
What would make me change my plan?
I would change my plan if two things happened before the demo. First, we would need to find the cause of the sudden problem. Second, we would need to complete all the necessary tests. In that case, I would feel confident about moving the solution to production before the demo.

---

## Q02
*Write the message itself, 120-200 words.*

I am writing to inform you about an incident that could affect payroll. Since 14:10 today, our document upload service has had problems in production, and about 35% of uploads are failing. Around 900 employees use this service.
We believe the cause is a storage problem, but we have not confirmed this yet.
We are now changing a configuration that could return the service to normal in about two hours. However, if this does not work, the solution could take one business day or longer. In that case, the payroll run on Friday at 17:00 could be affected.
For this reason, I would like to coordinate with the payroll team and prepare an alternative plan in case we cannot solve the problem in time. Could you please tell me who I should contact?
I will send you an update at 4pm today, even if the problem is not solved yet.

---

## Q03
*About 250 words.*

Overall structure
For the backend, I would use a modular monolith. Document generation would run as a separate process. Pricing would be an internal module with clear boundaries, so we could separate it from the main application later if necessary.
What do I choose?
One main application, divided into modules with clear boundaries.
Pricing as an internal module.
Document generation in a separate process, connected through a queue.
One relational database, because the data is mostly relational.
Gradual deployments, to reduce the risk of downtime.
What do I give up?
I give up the option to deploy and scale each module independently.
What do I discard, and why?
I discard a microservices architecture. It would need too much maintenance and too many deployments for a team of six developers.
What would make me change the decision?
I would change my decision if one module needed much more capacity than the others. In that case, I would extract it from the monolith and run it as a separate service.

---

## Q04
*About 200-250 words.*

Where does this design hurt most?
The biggest problem is the duplicated discount logic in the backend and the frontend. Discount rules change twice a month, and every change must be made in two places. If the two versions are different, the user may see one price and be charged another.
How would I resolve it?
I would keep a single discount calculator in the backend. First, I would use the scenarios from the three production defects to write tests and correct the logic there. Then, the Angular application would request the discount from the API and only display the result.
I would also divide OrderPageComponent progressively into small parts, instead of rewriting it all at once.
Where would I deliberately leave a violation in place?
OrderService as a coordinator. It would still know about several steps of the process, but it would delegate the work to other classes.
Simple validations on both sides, such as required fields. In Angular, they give the user immediate feedback. In the backend, they protect the data. This is duplication, but these rules rarely change, so the risk is low.
What would make me change my approach?
I would change my approach if the backend response were too slow for the user. In that case, I would allow an estimated discount in the client, but the backend would always decide the final value.


---

## Q05
*About 250 words.*

How I would split the story
The story is 34 points and our velocity is 30, so it is too big for one sprint. I would split it into four smaller stories:
Upload one PDF, with validation and error handling
Malware scanning
All required documents and completion of the registration
Review and approval
In this sprint, I would commit only to the first one. The sponsor would still see a working upload at the review.
What I would ask the product owner first
Which document is essential to complete the registration?
Is the registration complete when the document is uploaded, or when someone approves it?
What I would postpone or discard
I would postpone approval because we don't know who approves the documents yet. I would also postpone malware scanning, but only for the demo, where we would use test files.
Acceptance criteria for the first slice
If I upload a PDF of up to 10 MB, it appears with its name, date and the status "Received".
If the file is another type or is too large, it is rejected and I can see the reason.
If the upload fails, I see an error, I can try again, and no incomplete file is saved.
What would change my plan
If the feature is needed in production this sprint, malware scanning would become a priority. In that case, we would have to remove other work from the sprint.

---

## Q06
*About 200-250 words.*

What I would investigate first
CPU is low, but the thread count goes up. This suggests that threads are waiting, not working. My first hypothesis is that the slow partner API is blocking them. To confirm it, I would check three things during the same five-minute peaks:
The latency of the partner API
The application logs, especially the socket errors
The behavior of the database, if we have that data: slow queries, locks and active connections
What I would contain now
Short timeouts: I would set a limit of about 1 second for partner calls, so a slow response cannot block a thread for 3-5 seconds.
A limit on simultaneous calls to the partner: if the partner is slow, only part of our threads would be affected, and the rest of the API would keep working.
What I would postpone or discard
I would discard a full rollback for now because the regulatory change must stay live.
I would discard adding more threads or instances as a solution. It would only delay the problem, because the threads would still be waiting.
What would change my plan
If the partner responds well during the peaks, the cause is probably on our side. I would then check our connection pool and the new data-mapping layer.
If I find locks in the database, I would focus on the queries and transactions that cause them.

---

## Q07
*Write the message itself, 120-200 words.*

Hi team. Thanks for raising this. You're right: the current code slows us down, and the upgrade is overdue.
However, we won't make these changes before the release. Both affect the whole application, and we can't test them properly in three weeks. If something broke, it would be hard to find the cause.
Here is my proposal:
Now: fix the small, low-risk problems that bother you most.
Before the release: one person spends two days estimating the upgrade.
First sprint after the release: start upgrading Angular, one version at a time.
Then: try the new library in one module and decide.
Who would like to do the estimate? If you see any risk to the release, please tell me today.

---

## Q08
*About 200-250 words.*

My decision
I think the main problem is not BehaviorSubject itself. Users probably see stale data because several screens keep their own copy of the same data. For this reason, the application needs clear rules, not only a new library.
What I choose
I would use small stores, one for each area of the application, with NgRx SignalStore. It needs little code, so it is a good option for two developers, including a junior. I would follow two rules:
One owner for each piece of data: screens can read the data, but they can only change it through the store's methods.
Fresh order data: after each change, the store updates the affected orders or requests them again from the server.
I would migrate one screen at a time, starting with the screens where users see stale data.
What I give up
I give up a central history of all actions, which is useful for debugging. I accept this because the team is small and simple code is more important now.
What I discard
I discard keeping the current solution as it is. With three screens, we already have stale data. With 40 screens, the problem would grow and be harder to fix.
What would change my decision
I would change my plan if the cause is somewhere else, such as a backend cache. In that case, I would fix it first, because a new store would still show old data.

---

## Q09
*About 250-300 words.*

My strategy
I would first move the monolith to the cloud almost as it is. After that, I would separate only the module that needs it most. The goal is to run in the cloud within 12 months, not to rewrite the system.
Order
Prepare: list the six integrations, add monitoring, automate deployments, and write tests for the critical flows. We have no automated tests today, so this step comes first.
Test in the cloud: deploy the application to a test environment and check performance, the database and the integrations.
Move to production: migrate the application and the database together. We would practice the change before, to stay under two hours of downtime.
Stabilize and extract: when the system is stable, separate the module that changes every month.
Point of no return
This is the moment when the cloud database starts to receive real writes and they are no longer copied to the old system. Before that, we can go back easily. After that, going back would mean losing data.
What I discard
Rewriting the system as microservices: it is too risky for eight developers without tests in 12 months.
Moving the 400 stored procedures to Java or changing the database engine: this adds a lot of work and does not help us reach the goal.
What would change my plan
If our SQL Server uses features that the managed cloud service does not support, I would run it on virtual machines in the cloud. We would have more maintenance work, but we could keep the database as it is and protect the deadline.

---

## Q10
*About 200-250 words.*

Where and how I would store the events
20 million events per month is about 8 events per second on average. If each event is around 1 KB, we would store about 20 GB per month. SQL Server can manage this volume well.
What I choose
I would use SQL Server with a single table for all events. The common data, such as customer, event type and date, would have normal columns. The attributes that change by type would go in one JSON column.
I would also add an index by customer and date, so the application can read the last 50 events quickly. The nightly report could join the events directly with the customer table.
What I give up
I give up the easy horizontal scaling that Cosmos DB offers. I accept this because our current volume does not need it.
What I discard
Cosmos DB: it is good for reading events by customer, but the nightly report would need extra work to combine the data. The team also knows SQL Server much better.
One table for each type: we would have to combine about 30 tables to show one timeline.
What would change my decision
I would review this decision if the volume grew a lot, for example 10 times, and our tests showed that SQL Server was too slow or too expensive for the budget.


---

## Q11
*About 250-300 words.*

How I would implement it
My solution must balance four concerns: audit, privacy, latency and cost.
Which concern leads
The audit requirement leads because we need evidence for disputes. First, I would confirm with the auditor and the privacy officer which operations can end in a dispute. Then I would store two levels of data:
For all calls: a small record with the date, client, operation, result and a hash of the content.
Only for operations that can end in a dispute, such as payments or contracts: the full payload.
How I protect the others
Privacy: I would encrypt the data, limit who can read it, and delete it after seven years.
Latency: a Spring filter would capture the data, and the heavy processing would run in the background. The required evidence would be saved in a durable place first, so we don't lose it if the service stops.
Cost: I would compress the payloads and keep them in cheap, immutable object storage.
What I discard
I discard saving everything in the normal logs. It is expensive, and it exposes personal data to too many people.
What would change my decision
If the regulation requires us to keep every full request and response, I would store everything with the same protections and ask for a bigger budget.


---

## Q12
*About 250 words.*

What I do first
I would look at the data: how many orders are above 50,000, and where do the three days go? Maybe most of the time is waiting, not reviewing.
How I proceed
Then I would meet with sales and compliance to agree on one rule and put it in writing. Sales needs speed, and compliance needs control over large amounts, so both can get what they need.
Functional requirements
Up to 50,000: the order is approved automatically if it meets the agreed rules, such as complete data and available budget.
Above 50,000: the order needs two different approvers. The person who created the order cannot approve it.
Non-functional requirements
Time: 95% of orders up to 50,000 are approved in less than one minute. Larger orders are completed on the same working day.
Audit: the system records who made each decision, when and why. Nobody can change this record.
What I discard
I discard the checkbox to skip approval. Anyone could use it to avoid the control, and this is exactly what compliance wants to prevent.
What would change my decision
If most orders are above 50,000, automatic approval would help only a few of them. In that case, I would focus on making the double approval faster, for example by notifying both approvers at the same time.


---

## Q13
*Write the note itself, 120-200 words.*

You want the new partner live on the original date, and I'd like that too. But I'm worried we would connect them before we're ready, so I recommend waiting two weeks.
Our last three releases had four integration defects, which cost 120 hours of support. With 80 hours of work, we can add automated tests that catch many of these problems early. We could recover that time in about two releases.
If you need to keep the date, we can test only the critical flows, but both partners would face more risk.
Could you tell me by Friday which option you prefer? If the delay affects a contract, let's talk, because that could change my recommendation.

---

## Q14
*About 200 words.*

What I check first
Nobody has measured the problem yet, so I don't want to guess. I would record the screen with Chrome DevTools and Angular DevTools, using a mid-range laptop or a limited CPU. I want to see where the time goes: creating rows, running the pipe, or change detection.
What I change now
If the recording confirms it, I would start with two small changes:
Add trackBy with the order ID. It is low risk, and it stops Angular from creating all 800 rows again when the data arrives.
Update only the orders that changed. I would also group the WebSocket messages into one update.
I would measure again after each change, so we know which one really helped.
What I postpone or discard
I would not rewrite the screen or change the library before Friday. With two developers and so little time, we could easily create new bugs.
What would change my plan
If the page is still slow after these changes, I would consider virtual scrolling, so the browser only draws the visible rows. If we can't test it properly by Friday, I would turn off the live column for now.


---

## Q15
*About 250 words.*
Which principles are in tension
DRY (Don't Repeat Yourself): this is why the library exists. The team wanted to write each helper method only once.
Loose coupling: each service should be able to change and deploy on its own. Today, one change in Utils can affect all four services.
Both ideas are good, but here we followed the first one too far.
What I do now
In the next sprint, I would do two things:
Find the exact cause of the outage. I want to understand why one change forced us to redeploy everything.
Set a fixed version of the library in each service. Then each service can upgrade when it is ready, not when the library changes.
What I defer
I would split the library into small modules by topic, such as dates or security, but only after the release. It is useful work, but doing it now would add risk.
Where I let a principle bend
I would let DRY bend. Simple methods, or methods used by only one service, can be copied into that service. A little duplication costs less than an outage in four services.
What would change my approach
If the real cause was our deployment process and not the library, I would fix that process first. Otherwise, the same problem could happen again.

---

## Q16
*Write the message itself, 120-200 words.*
I recommend offering the AI assistant to all developers, but not making it mandatory yet.
Think of it as a helper that writes drafts very quickly. It saves time, but someone still has to check the work.
In our six-week test, the team proposed 30% more changes, but review time also grew by 25%. Two errors came from AI-written code that nobody had checked. So we saw more activity, but we can't say we delivered 40% faster.
I suggest a three-month voluntary period with one firm rule: a person must review all AI-written code. We would measure delivery time and errors, and then decide with better information.
Would you be comfortable with this plan?
