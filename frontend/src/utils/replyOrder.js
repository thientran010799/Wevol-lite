// Keeps an older reply from replacing newer data. Requests are numbered when they are
// sent, and a reply counts only if nothing sent later has been applied.
export function createReplyOrder() {
  let sent = 0
  let applied = 0
  return {
    next: () => ++sent,
    isOutdated: (order) => order < applied,
    applied: (order) => { applied = order },
  }
}
